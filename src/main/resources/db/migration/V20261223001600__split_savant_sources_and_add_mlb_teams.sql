-- ADR-001 반영: 원천 테이블 1:1 분리 및 MLB 팀 마스터 추가
-- 주의: V1__init.sql은 불변 유지하며 증분 마이그레이션으로만 변경한다.

-- 1. MLB 팀 마스터 (30개 구단; 2026 players API currentTeam.name 누락 대응)
CREATE TABLE mlb_teams (
    team_id      INT          NOT NULL PRIMARY KEY COMMENT '공식 MLB teamId',
    name_en      VARCHAR(64)  NOT NULL COMMENT '영문 팀명',
    abbreviation VARCHAR(16)  NOT NULL COMMENT '팀 약어 (LAD, SF, ATH 등)',
    team_code    VARCHAR(16)  NULL COMMENT 'MLB 내부 팀 코드',
    active       BOOLEAN      NOT NULL DEFAULT TRUE COMMENT '활성 구단 여부',
    updated_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_mlb_teams_abbr (abbreviation)
) ENGINE=InnoDB;

-- 2. 공식 시즌 누적 성적: 트레이드 선수 소속 팀 수 보존
ALTER TABLE player_season_stats
    ADD COLUMN num_teams TINYINT NOT NULL DEFAULT 1 COMMENT '소속 팀 수 (시즌 중 트레이드 시 2 이상)' AFTER team_id;

-- 3. Savant 퍼센타일 테이블: 순수 백분위만 유지 (원시 지표는 출처별 테이블로 분리)
ALTER TABLE savant_percentiles
    DROP COLUMN raw_sprint_speed,
    DROP COLUMN raw_oaa,
    DROP COLUMN raw_arm_strength;

-- 4. Savant 주력 원천 테이블 (sprint_speed CSV)
CREATE TABLE savant_sprint_speed (
    player_id        BIGINT       NOT NULL COMMENT '공식 MLBAM personId',
    game_year        SMALLINT     NOT NULL COMMENT '시즌 연도',
    position         VARCHAR(10)  NULL COMMENT '해당 시즌 주력 리더보드 포지션',
    team_abbr        VARCHAR(16)  NULL COMMENT 'CSV 팀 약어',
    competitive_runs INT          NULL COMMENT '경쟁 질주 횟수',
    bolts            INT          NULL COMMENT '30 ft/s 이상 질주 횟수',
    hp_to_1b         DECIMAL(5,2) NULL COMMENT '홈-1루 평균 도달 시간 (초)',
    sprint_speed     DECIMAL(5,2) NULL COMMENT '실측 주력 (ft/s)',
    updated_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (player_id, game_year),
    INDEX idx_sprint_year (game_year)
) ENGINE=InnoDB;

-- 5. Savant 수비 범위 OAA 원천 테이블 (outs_above_average CSV)
CREATE TABLE savant_oaa (
    player_id                  BIGINT       NOT NULL COMMENT '공식 MLBAM personId',
    game_year                  SMALLINT     NOT NULL COMMENT '시즌 연도',
    primary_pos                VARCHAR(10)  NULL COMMENT '해당 시즌 수비 포지션 (예: 2025 CF -> 2026 RF)',
    display_team_name          VARCHAR(32)  NULL COMMENT 'CSV 표시 팀명',
    outs_above_average         SMALLINT     NULL COMMENT '실측 OAA 수치',
    fielding_runs_prevented    SMALLINT     NULL COMMENT '수비 득점 방지 (FRV)',
    actual_success_rate        TINYINT      NULL COMMENT '실제 아웃 성공률 (%)',
    adj_estimated_success_rate TINYINT      NULL COMMENT '기대 아웃 성공률 (%)',
    updated_at                 DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (player_id, game_year),
    INDEX idx_oaa_year (game_year)
) ENGINE=InnoDB;

-- 6. Savant 송구 강도 원천 테이블 (arm-strength CSV; team_name='NA'라 팀 컬럼 제외)
CREATE TABLE savant_arm_strength (
    player_id        BIGINT       NOT NULL COMMENT '공식 MLBAM personId',
    game_year        SMALLINT     NOT NULL COMMENT '시즌 연도',
    primary_pos      VARCHAR(10)  NULL COMMENT 'CSV 포지션 코드',
    total_throws     INT          NULL COMMENT '측정 송구 횟수',
    arm_overall      DECIMAL(5,2) NULL COMMENT 'Savant 기준 송구 속도 (mph)',
    max_arm_strength DECIMAL(5,2) NULL COMMENT '최고 송구 속도 (mph)',
    updated_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (player_id, game_year),
    INDEX idx_arm_year (game_year)
) ENGINE=InnoDB;
