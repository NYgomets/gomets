-- 과거 연도 재수집 시 players 마스터의 현재 팀/포지션 역행 덮어쓰기 방지
ALTER TABLE players
    ADD COLUMN latest_season_year SMALLINT NULL COMMENT '마스터 프로필에 반영된 최신 시즌 연도' AFTER active;
