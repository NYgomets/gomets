-- gomets MySQL 8.0 초기 스키마 (v1.1 - 백트래킹 검증 반영)
-- 대상 데이터베이스: gomets

CREATE DATABASE IF NOT EXISTS gomets
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE gomets;

-- 1. MLB 선수 마스터 (5년 기준 약 3,000 ~ 4,000명)
CREATE TABLE IF NOT EXISTS players (
    player_id       BIGINT       NOT NULL PRIMARY KEY COMMENT '공식 MLBAM personId',
    name_en         VARCHAR(120) NOT NULL COMMENT '영문 선수명',
    name_ko         VARCHAR(120) NULL COMMENT '한글 선수명 (주요 선수 매핑)',
    name_chosung    VARCHAR(120) NULL COMMENT '한글 초성 검색용 (예: ㅇㅈㅎ)',
    primary_pos     VARCHAR(10)  NULL COMMENT '주 포지션 약어',
    bat_side        CHAR(1)      NULL COMMENT '타석 방향 (L/R/S)',
    pitch_hand      CHAR(1)      NULL COMMENT '투구 손 (L/R)',
    current_team_id INT          NULL COMMENT '소속 팀 MLB ID',
    current_team    VARCHAR(16)  NULL COMMENT '소속 팀 약어',
    active          BOOLEAN      NOT NULL DEFAULT TRUE COMMENT '현역 여부',
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    INDEX idx_players_name_en (name_en),
    INDEX idx_players_name_ko (name_ko)
) ENGINE=InnoDB;

-- 2. 선수 계약 시드 테이블 (주요 계약 약 200 ~ 1,000건)
CREATE TABLE IF NOT EXISTS player_contracts (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    player_id         BIGINT       NOT NULL COMMENT '선수 ID',
    start_year        SMALLINT     NOT NULL COMMENT '계약 시작 연도',
    end_year          SMALLINT     NOT NULL COMMENT '계약 종료 연도',
    years             TINYINT      NOT NULL COMMENT '계약 총 연수',
    total_amount_usd  BIGINT       NOT NULL COMMENT '계약 총액 (USD)',
    aav_usd           BIGINT       NOT NULL COMMENT '연평균 금액 AAV (USD)',
    team_abbr         VARCHAR(16)  NULL COMMENT '계약 당시 팀 약어',
    source            VARCHAR(64)  NOT NULL DEFAULT 'curated-seed' COMMENT '데이터 출처',
    updated_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_contract_player_start (player_id, start_year),
    CONSTRAINT fk_contract_player FOREIGN KEY (player_id) REFERENCES players (player_id)
) ENGINE=InnoDB;

-- 3. 공식 시즌 누적 성적 (타자 + 투수 공용, 계약 영수증 분모)
CREATE TABLE IF NOT EXISTS player_season_stats (
    player_id         BIGINT      NOT NULL,
    game_year         SMALLINT    NOT NULL,
    stat_group        VARCHAR(16) NOT NULL COMMENT 'hitting 또는 pitching',
    team_id           INT         NULL COMMENT '최종/집계 소속 팀 ID',
    games_played      INT         NOT NULL DEFAULT 0 COMMENT '출장 경기 수',
    -- 공통 / 타자 & 투수 피안타·볼넷·삼진
    plate_appearances INT         NOT NULL DEFAULT 0 COMMENT '타석 수 (PA)',
    at_bats           INT         NOT NULL DEFAULT 0 COMMENT '타수 (AB)',
    hits              INT         NOT NULL DEFAULT 0 COMMENT '안타 (투수는 피안타)',
    home_runs         INT         NOT NULL DEFAULT 0 COMMENT '홈런 (투수는 피홈런)',
    rbi               INT         NOT NULL DEFAULT 0 COMMENT '타점',
    strikeouts        INT         NOT NULL DEFAULT 0 COMMENT '삼진 (투수는 탈삼진)',
    walks             INT         NOT NULL DEFAULT 0 COMMENT '볼넷 (투수는 볼넷 허용)',
    avg               DECIMAL(5,3) NULL COMMENT '타율 / 피안타율',
    obp               DECIMAL(5,3) NULL COMMENT '출루율',
    slg               DECIMAL(5,3) NULL COMMENT '장타율',
    ops               DECIMAL(5,3) NULL COMMENT 'OPS',
    -- 투수 전용 지표 (이닝은 소수점 .1/.2 오차 방지를 위해 총 아웃카운트 정수로 저장)
    games_started     INT         NOT NULL DEFAULT 0 COMMENT '선발 등판 수',
    outs_pitched      INT         NOT NULL DEFAULT 0 COMMENT '소화 아웃 카운트 (3 outs = 1 IP)',
    earned_runs       INT         NOT NULL DEFAULT 0 COMMENT '자책점',
    wins              INT         NOT NULL DEFAULT 0 COMMENT '승',
    losses            INT         NOT NULL DEFAULT 0 COMMENT '패',
    saves             INT         NOT NULL DEFAULT 0 COMMENT '세이브',
    holds             INT         NOT NULL DEFAULT 0 COMMENT '홀드',
    batters_faced     INT         NOT NULL DEFAULT 0 COMMENT '상대 타자 수',
    era               DECIMAL(6,2) NULL COMMENT '평균자책점 ERA',
    whip              DECIMAL(5,2) NULL COMMENT '이닝당 출루허용률 WHIP',
    updated_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (player_id, game_year, stat_group)
) ENGINE=InnoDB;

-- 4. 공식 Baseball Savant 리더보드 퍼센타일 & 원시 수비/주력 지표 (타자/투수 헤더 실측 반영)
CREATE TABLE IF NOT EXISTS savant_percentiles (
    player_id            BIGINT      NOT NULL,
    game_year            SMALLINT    NOT NULL,
    player_type          VARCHAR(16) NOT NULL COMMENT 'batter 또는 pitcher',
    -- 공통 타구/기대/투구 결과 지표 백분위 (1~100)
    xwoba_pct            TINYINT     NULL COMMENT 'xwOBA 백분위',
    xba_pct              TINYINT     NULL COMMENT 'xBA 백분위',
    xslg_pct             TINYINT     NULL COMMENT 'xSLG 백분위',
    xiso_pct             TINYINT     NULL COMMENT 'xISO 백분위',
    xobp_pct             TINYINT     NULL COMMENT 'xOBP 백분위',
    brl_pct              TINYINT     NULL COMMENT '총 배럴 수(brl) 백분위',
    brl_percent_pct      TINYINT     NULL COMMENT 'Barrel % 백분위',
    exit_velocity_pct    TINYINT     NULL COMMENT '평균 타구속도 백분위',
    max_ev_pct           TINYINT     NULL COMMENT '최고 타구속도(max_ev) 백분위',
    hard_hit_pct         TINYINT     NULL COMMENT '강한 타구 비율 백분위',
    k_pct                TINYINT     NULL COMMENT 'K % 백분위',
    bb_pct               TINYINT     NULL COMMENT 'BB % 백분위',
    whiff_pct            TINYINT     NULL COMMENT '헛스윙률 백분위',
    chase_pct            TINYINT     NULL COMMENT '유인구 스윙률 백분위',
    arm_strength_pct     TINYINT     NULL COMMENT '송구 강도 백분위',
    -- 타자/야수 전용 백분위
    sprint_speed_pct     TINYINT     NULL COMMENT '주력 백분위 (타자 전용)',
    oaa_pct              TINYINT     NULL COMMENT '수비 범위 OAA 백분위 (타자 전용)',
    bat_speed_pct        TINYINT     NULL COMMENT '배트 스피드 백분위 (타자, 2023 하반기~)',
    squared_up_pct       TINYINT     NULL COMMENT '정타 비율 백분위 (타자, 2023 하반기~)',
    swing_length_pct     TINYINT     NULL COMMENT '스윙 길이 백분위 (타자, 2023 하반기~)',
    -- 투수 전용 백분위
    xera_pct             TINYINT     NULL COMMENT '기대 평균자책점 xERA 백분위 (투수 전용)',
    fb_velocity_pct      TINYINT     NULL COMMENT '패스트볼 구속 백분위 (투수 전용)',
    fb_spin_pct          TINYINT     NULL COMMENT '패스트볼 회전수 백분위 (투수 전용)',
    curve_spin_pct       TINYINT     NULL COMMENT '커브 회전수 백분위 (투수 전용)',
    -- 별도 리더보드 CSV 실측 원시값
    raw_sprint_speed     DECIMAL(5,2) NULL COMMENT '실측 주력 (ft/s)',
    raw_oaa              SMALLINT     NULL COMMENT '실측 OAA 수치',
    raw_arm_strength     DECIMAL(5,2) NULL COMMENT '실측 송구 속도 (mph)',
    updated_at           DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (player_id, game_year, player_type),
    INDEX idx_savant_year_type (game_year, player_type)
) ENGINE=InnoDB;

-- 5. 배치 수집 체크포인트 (멱등성 보장 및 중단 재개용)
CREATE TABLE IF NOT EXISTS ingestion_checkpoints (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_name        VARCHAR(64)  NOT NULL COMMENT '배치 잡 이름',
    chunk_key       VARCHAR(64)  NOT NULL COMMENT '수집 청크 키 (예: 2025-07-01_2025-07-03)',
    status          VARCHAR(16)  NOT NULL COMMENT 'PENDING, RUNNING, COMPLETED, FAILED',
    row_count       INT          NOT NULL DEFAULT 0 COMMENT '적재 행 수',
    attempt_count   INT          NOT NULL DEFAULT 0 COMMENT '시도 횟수',
    last_error      VARCHAR(500) NULL COMMENT '마지막 실패 사유',
    started_at      DATETIME(3)  NULL,
    completed_at    DATETIME(3)  NULL,
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_job_chunk (job_name, chunk_key)
) ENGINE=InnoDB;

-- 6. 투구 단위 Statcast 팩트 테이블 (5시즌 약 350만 ~ 400만 행)
-- [백트래킹 수정] game_date 조건만으로도 파티션 프루닝이 동작하도록 RANGE COLUMNS (game_date) 적용
-- [비교안 A - 기본 활성] 자연 복합 PK (game_date, game_pk, at_bat_number, pitch_number)
-- [비교안 B - 벤치마크 비교용]
--   id BIGINT NOT NULL AUTO_INCREMENT, ... PRIMARY KEY (id, game_date),
--   UNIQUE KEY uk_pitch (game_date, game_pk, at_bat_number, pitch_number)
CREATE TABLE IF NOT EXISTS statcast_pitches (
    game_date              DATE         NOT NULL COMMENT '경기 일자 (파티션 키)',
    game_pk                INT          NOT NULL COMMENT 'MLB 공식 경기 ID',
    at_bat_number          SMALLINT     NOT NULL COMMENT '경기 내 타석 순번',
    pitch_number           TINYINT      NOT NULL COMMENT '타석 내 투구 순번',
    game_year              SMALLINT     NOT NULL COMMENT '시즌 연도',
    game_type              CHAR(1)      NOT NULL COMMENT '경기 유형 (R: 정규시즌 등)',
    batter_id              BIGINT       NOT NULL COMMENT '타자 MLBAM ID',
    pitcher_id             BIGINT       NOT NULL COMMENT '투수 MLBAM ID',
    stand                  CHAR(1)      NULL COMMENT '타자 타석 방향 (L/R)',
    p_throws               CHAR(1)      NULL COMMENT '투수 투구 손 (L/R)',
    pitch_type             VARCHAR(8)   NULL COMMENT '구종 코드 (FF, SL, CH 등)',
    pitch_name             VARCHAR(40)  NULL COMMENT '구종 영문명',
    release_speed          DECIMAL(5,2) NULL COMMENT '구속 (mph)',
    release_spin_rate      SMALLINT     NULL COMMENT '회전수 (rpm)',
    balls                  TINYINT      NULL COMMENT '투구 전 볼 카운트',
    strikes                TINYINT      NULL COMMENT '투구 전 스트라이크 카운트',
    outs_when_up           TINYINT      NULL COMMENT '아웃 카운트',
    inning                 TINYINT      NULL COMMENT '이닝',
    zone                   TINYINT      NULL COMMENT '스트라이크 존 구역 (1~14)',
    pitch_call_type        CHAR(1)      NULL COMMENT 'CSV type 컬럼 (S: 스트라이크, B: 볼, X: 인플레이)',
    description            VARCHAR(40)  NULL COMMENT '투구 세부 결과 (swinging_strike 등)',
    events                 VARCHAR(40)  NULL COMMENT '타석 최종 결과 (single, home_run, strikeout 등)',
    bb_type                VARCHAR(20)  NULL COMMENT '타구 유형 (ground_ball, fly_ball 등)',
    launch_speed           DECIMAL(5,2) NULL COMMENT '타구 속도 (mph)',
    launch_angle           DECIMAL(5,2) NULL COMMENT '발사 각도 (도)',
    hit_distance_sc        SMALLINT     NULL COMMENT '비거리 (ft)',
    launch_speed_angle     TINYINT      NULL COMMENT '타구 질 분류 (6 = Barrel)',
    estimated_ba           DECIMAL(6,4) NULL COMMENT '기대 타율 xBA',
    estimated_slg          DECIMAL(6,4) NULL COMMENT '기대 장타율 xSLG',
    estimated_woba         DECIMAL(6,4) NULL COMMENT '기대 가중출루율 xwOBA',
    woba_value             DECIMAL(5,3) NULL COMMENT '실제 wOBA 가중치',
    woba_denom             TINYINT      NULL COMMENT 'wOBA 분모 포함 여부 (0 또는 1)',
    babip_value            TINYINT      NULL COMMENT 'BABIP 값',
    iso_value              TINYINT      NULL COMMENT 'ISO(순장타율) 값',
    delta_run_exp          DECIMAL(6,4) NULL COMMENT '득점 기대값 변화 (RE24)',
    bat_speed              DECIMAL(5,2) NULL COMMENT '배트 스피드 (2023 하반기 이전 데이터는 NULL)',
    swing_length           DECIMAL(5,2) NULL COMMENT '스윙 길이 (2023 하반기 이전 데이터는 NULL)',
    PRIMARY KEY (game_date, game_pk, at_bat_number, pitch_number),
    -- 선수 + 날짜 범위로 1차 축소(약 200~15,000행) 후 세부 필터링
    INDEX idx_pitches_batter_date (batter_id, game_date, pitch_type, p_throws),
    INDEX idx_pitches_pitcher_date (pitcher_id, game_date, pitch_type, stand),
    -- 기록 정정 시 game_pk 단위 삭제 후 재적재하기 위한 보조 인덱스
    INDEX idx_pitches_game_pk (game_pk, game_date)
) ENGINE=InnoDB
PARTITION BY RANGE COLUMNS (game_date) (
    PARTITION p2022 VALUES LESS THAN ('2023-01-01'),
    PARTITION p2023 VALUES LESS THAN ('2024-01-01'),
    PARTITION p2024 VALUES LESS THAN ('2025-01-01'),
    PARTITION p2025 VALUES LESS THAN ('2026-01-01'),
    PARTITION p2026 VALUES LESS THAN ('2027-01-01'),
    PARTITION pmax  VALUES LESS THAN (MAXVALUE)
);
