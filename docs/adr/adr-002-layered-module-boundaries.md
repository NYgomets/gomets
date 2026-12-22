# ADR-002: 모듈 경계 및 얇은 3계층 구조 확정 (`savant` 분리, `ArchUnit` 강화)

- **상태**: 승인
- **작성일**: 2026-12-23
- **관련 브랜치**: `chore/refactor-module-layout` (Slice 3 착수 전 선행 정리)

## 배경 (Context)
Slice 2 완료 시점의 패키지 구조는 플랫(`com.gomets.player`, `com.gomets.ingestion`)이었고, 실제 import 점검 결과 다음 결합이 확인되었다.

1. `PlayerSavantIngestionService`가 `player`의 내부 Repository 4개(`MlbTeamRepository`, `PlayerSeasonStatsRepository`, `PlayerUpsertService`, `SavantMetricsRepository`)와 `PlayerModels` 레코드 7종을 직접 참조하고 있었다.
2. `SeasonIngestionParsers`가 `player`의 `PlayerModels` 한 파일(217줄)에 의존하고 있었다.
3. `common/KoreanChosung.java`는 `player` 2곳에서만 쓰였다.
4. `player` 모듈에 ① 선수·팀 마스터/검색, ② 공식 시즌 누적 스탯, ③ Baseball Savant 퍼센타일·원시 지표·한국어 해설이 함께 섞여 있었다.

## 검토한 대안 (Options)
1. **`woowacourse-teams/2026-shout-outz`식 4중 분리 (`Entity` ↔ `Domain` ↔ `Mapper` ↔ `RepositoryImpl`) 전면 도입**
   - 기각 사유: `gomets`는 사용자 상태 전이 중심 OLTP 앱이 아니라 **외부 데이터 수집(`ingestion`) + 읽기/동적 집계(`analytics`/`savant`) + 무상태 계산(`contract`)** 백엔드다. JPA와 `JdbcClient`/`JdbcTemplate` 하이브리드 전략에서 매 테이블마다 4중 변환 코드를 두는 것은 보일러플레이트 대비 실익이 낮다.
2. **기존 플랫 구조 유지 (Option A)**
   - 장점: 즉시 Slice 3 착수 가능 (`statcast_pitches`는 `players` FK 없음)
   - 단점: Slice 3에서 `ingestion`·`analytics`를 계층형으로 추가하면 `player`만 플랫으로 남아 혼재 상태가 지속된다.
3. **얇은 3계층 + `savant` 분리 + ArchUnit 경계 강화 선행 (Option B 채택)**
   - 장점: HTTP URL·JSON·DB 스키마 변경 0인 기계적 PR 1개로 깨끗한 기반을 먼저 확정하고, Slice 3(`statcast_pitches`, 40k행 청킹, PK A vs B 벤치마크)를 처음부터 일관된 경계 위에 쌓을 수 있다.

## 결정 (Decision)
- **최종 모듈 구획 (6개)**:
  - `common` (`exception`, `util`): 진짜 공용 기술 관심사만 배치 (`CsvParser`, `NotFoundException`, `GlobalExceptionHandler`).
  - `player` (`web`, `service`, `persistence`): `players`, `mlb_teams`, `player_season_stats`, 초성 검색 (`KoreanChosung` 이동).
  - `savant` (`web`, `service`, `persistence`): `savant_percentiles`, `savant_sprint_speed`, `savant_oaa`, `savant_arm_strength`, `SavantMetricCatalog`. 기존 `GET /api/players/{playerId}/savant` URL은 그대로 유지한다.
  - `contract` (`web`, `service`, `persistence`): `player_contracts` 및 가성비 영수증/시뮬레이션 (Slice 4 예정).
  - `analytics` (`web`, `service`, `persistence`): `statcast_pitches` 소유 및 동적 스플릿 엔진 (Slice 3~4 예정).
  - `ingestion` (`web`, `service`, `client`, `parser`, `persistence`): 배치 쓰기 오케스트레이터 (`ingestion_checkpoints`만 직접 소유, 타 모듈 쓰기는 공개 `UpsertService` 호출).
- **DTO 분리**: `PlayerModels.java`를 각 모듈의 `service/dto/`, `web/dto/` 개별 `record` 파일로 분리한다.
- **ArchUnit 강제 규칙 (`ModuleBoundaryTest`)**:
  - 모듈 간 순환 참조 금지
  - `common` → 도메인 모듈 의존 금지
  - 도메인 모듈 → 루트 패키지(`com.gomets`) 의존 금지
  - 모든 모듈 내부 `..web..` → `..persistence..` 직접 의존 금지
  - 모든 모듈(`player`, `savant`, `contract`, `analytics`, `ingestion`) → 타 모듈 `..persistence..` 직접 의존 금지

## 검증 근거 (Evidence)
- `.\gradlew.bat check integrationTest --console=plain` 통과 (`BUILD SUCCESSFUL in 46s`, 경고 0건): `:test` **32/32** (`ModuleBoundaryTest` 9/9 포함), `:integrationTest` **1/1** (`GometsApplicationTests`).
- `src/main/resources/db/migration/`, `src/main/resources/application*.yml`, `build.gradle` 변경 0건.
- 모든 테스트 클래스가 본 코드 패키지를 미러링하도록 이동·분리됨 (`CsvParserTest`, `KoreanChosungTest`, `PlayerControllerWebMvcTest`, `SavantControllerWebMvcTest`, `ExternalStatsClientTest` 등).

## 결과 및 영향 (Consequences)
- `Entity` ↔ `Domain` ↔ `Mapper` 3중 분리와 단일 구현체 `Repository` 인터페이스는 도입하지 않는다.
- 향후 Slice 3에서 `statcast_pitches`는 `analytics.persistence`가 소유하고, `ingestion`은 `analytics.service`의 배치 진입점을 호출하는 일관된 구조를 따른다.
- 추후 사용자 쓰기 도메인(로그인, 관심 선수 저장, 영수증 공유 등)이 추가된다면 이 결정을 재검토한다.
