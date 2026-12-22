# gomets — 프로젝트 명세 및 범위 제한 (v1 MVP)

## 1. 핵심 목표
**Java 25 + Spring Boot + MySQL 8.0 + Redis 7** 기반으로, 로컬 PC 환경에서 실제 배포·운영 가능한 수준의 MLB 데이터 분석 백엔드를 구축한다.
1. **계약 가성비 영수증** (`bleacherreceipts.com` 스타일): 안타·홈런·타점·삼진당 계약 비용 산출 및 사용자 커스텀 계약 조건(연수/총액) 시뮬레이션
2. **한국어 Baseball Savant 뷰어**: 공식 1~100 퍼센타일 및 원시 Statcast 지표(`xwOBA`, `Barrel %`, `Exit Velocity`, `Bat Speed`, `OAA`, `Sprint Speed`, `Arm Strength`)의 한국어 해설 제공
3. **5년 치 투구 단위 동적 스플릿 엔진**: 약 350만~400만 행의 Statcast 투구 데이터에서 **필수 선수(`batter_id` 또는 `pitcher_id`)**, 기간(최근 7/15/30일 또는 범위), 구종, 상대 투수/타자 좌우, 볼카운트 조건별 실시간 집계 및 선수 비교

## 2. 검증된 외부 데이터 소스
| 데이터 항목 | 출처 (Endpoint) | 확인된 제약 및 주의사항 |
| :--- | :--- | :--- |
| 현역 선수 메타데이터 | `statsapi.mlb.com/api/v1/sports/1/players?season={year}` | 무료, 인증키 불필요; `id`가 Savant `player_id`와 일치 |
| 정규시즌 누적 스탯 | `statsapi.mlb.com/api/v1/stats?stats=season&group=hitting\|pitching&season={year}&playerPool=ALL` | 계약 영수증 분모 계산용 공식 시즌 스탯 |
| Savant 공식 퍼센타일 & 리더보드 | `baseballsavant.mlb.com/leaderboard/percentile-rankings?...&csv=true` (외 `sprint_speed`, `outs_above_average`) | 1~100 공식 백분위 및 수비(`OAA`)/주력(`Sprint Speed`) 실측치 제공 |
| 투구별 Statcast 데이터 | `baseballsavant.mlb.com/statcast_search/csv` | **1회 요청 최대 40,000행 제한** → 날짜 단위 청킹 + Rate Limit 필수; `bat_speed`/`swing_length`는 2023년 하반기 이전 `NULL` |
| 선수 계약/연봉 데이터 | 큐레이션 시드 CSV (`player_contracts`) | 공식 무료 MLB 계약 API 부재 → 주요 계약 시드 + 유저 커스텀 시뮬레이션으로 보완 |

## 3. 제외 범위 (Non-Goals — v1에서는 구현하지 않음)
- KBO 데이터 크롤링 제외
- 실시간 팬 투표, 커뮤니티 댓글, OAuth 소셜 로그인 제외
- Elasticsearch / ClickHouse 미도입: 선수 자동완성(~3,000~4,000명)은 인메모리/Redis Prefix 매칭으로 처리하고, 동적 스플릿은 `player_id`를 필수로 받아 MySQL 파티셔닝 + 복합 인덱스로 해결
- `player_id` 조건 없는 리그 전체 임의 투구 검색 미지원
- 실측된 병목 근거 없는 Kafka 도입 및 MSA 분리 금지

## 4. 예정된 Real MySQL 검증 실험
1. **PK 설계 트레이드오프 벤치마크** (1차 1시즌 ~70만 행 → 5시즌 확장 검증):
   - **비교안 A**: 자연 복합 PK `(game_date, game_pk, at_bat_number, pitch_number)` (별도 Unique Index 체크 없음)
   - **비교안 B**: 대리키 `AUTO_INCREMENT` PK `(id, game_date)` + `UNIQUE KEY uk_pitch (game_date, game_pk, at_bat_number, pitch_number)`
   - **측정 지표**: 배치 INSERT 처리량, InnoDB 인덱스 크기(`information_schema.TABLES`), 버퍼 풀 사용량, 동적 스플릿 쿼리 `EXPLAIN FORMAT=JSON`
2. **파티션 프루닝 & 인덱스 검증**: `RANGE COLUMNS (game_date)` 기반에서 최근 7/15/30일 및 시즌 단위 조회가 대상 연도 파티션만 읽고 Full Table Scan을 타지 않는지 검증. (기록 정정으로 `game_date`가 달라지는 경기는 `game_pk` 단위로 교체 적재해 고아 행 방지)
3. **Cache Stampede & Rate Limit 검증**: 제한된 Docker RAM/CPU 상한 환경에서 특정 선수 조회 스파이크 시 방어 동작 실측

## 5. 확정된 구현·하네스 기준 (v1)
- **빌드 도구 & 프레임워크**: Gradle Groovy DSL (`build.gradle`, Gradle Wrapper `9.9.4`), Spring Boot `4.2.1`, Java `25.0.2`, 단일 모듈 (`com.gomets.{player,savant,contract,ingestion,analytics,common}`, 내부 얇은 `web`/`service`/`persistence` 계층 + `ingestion`의 `client`/`parser`) + ArchUnit `1.5.1` 경계 검증 ([ADR-002](adr/adr-002-layered-module-boundaries.md))
- **스키마 마이그레이션**: Flyway (`src/main/resources/db/migration/` 단일 진실 공급원, `ddl-auto: validate`). 초기 [V1__init.sql](../src/main/resources/db/migration/V1__init.sql)은 불변 유지하고 이후 마이그레이션은 `VyyyyMMddHHmmss__<설명>.sql` 형식으로 추가한다. 기존 로컬 DB는 `local` 프로파일의 `baseline-on-migrate: true` (`baseline-version: 1`)로 수용하고 `prod`는 `false`로 엄격 관리
- **설계 결정 & 릴리스 문서**: [docs/adr/](adr/) (`adr-000-template.md`), [docs/릴리스규칙.md](릴리스규칙.md) (`develop` → `main` merge commit = `v*` 릴리스 태그)
- **DB 접근 계층 (역할 분리 하이브리드)**:
  - **JPA (`OSIV=false`)**: 소량 CRUD·상태 관리 테이블 (`players`, `player_contracts`, `ingestion_checkpoints`)
  - **`JdbcClient` / `JdbcTemplate.batchUpdate`**: 대량 배치·Upsert·동적 스플릿 집계 테이블 (`statcast_pitches`, `player_season_stats`, `savant_percentiles`)
- **MCP 전략**: `Context7` 단독 유지 (MySQL 실행계획·스키마 검증은 `gomets_ro` + `mysql-explain-check` 스킬로 처리)
- **하네스 1단계 (경량) + ArchUnit + Golden Dataset**: `.agents/hooks.json`의 `PreToolUse` 파괴적 명령 안전 가드(`force_ask`) + `GEMINI.md` 자동 백트래킹 규칙 + 온디맨드 스킬 2종 (`schema-backtrack-check`, `mysql-explain-check`) + `ModuleBoundaryTest` + `src/test/resources/golden/` 실측 픽스처
- **원천 분리 & 서빙 원칙**: [ADR-001](adr/adr-001-source-separated-savant-tables.md) — `mlb_teams` 및 Savant 4종(`savant_percentiles`, `savant_sprint_speed`, `savant_oaa`, `savant_arm_strength`)은 출처별 1:1 원천 테이블로 분리하고 `PK LEFT JOIN`으로 즉석 조립한다. `summary_*` 가공 마트 테이블은 `statcast_pitches`(350~400만 행) 실측 병목 시점에만 도입한다.
- **환경 분리 원칙**: 엔진·버전·문자셋·타임존·스키마는 `dev`/`prod` 동일 유지, 시크릿·포트 노출·데이터 규모·리소스 상한은 Spring 프로파일(`local`/`prod`), `.env.example`, `docker-compose.prod.yml` 오버라이드로 분리
