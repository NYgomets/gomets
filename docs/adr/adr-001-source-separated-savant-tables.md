# ADR-001: Savant 원천 테이블 1:1 분리 및 가공 마트(Read Model) 지연 도입

- **상태**: 승인
- **작성일**: 2026-12-23
- **관련 슬라이스**: Slice 2 (`player` + `ingestion`)

## 배경 (Context)
`V1__init.sql`은 Baseball Savant 리더보드 4종 CSV(`percentile-rankings`, `sprint_speed`, `outs_above_average`, `arm-strength`)를 단일 `savant_percentiles` 테이블에 통합하는 구조였다. Slice 2 착수 전 실제 `2022~2026` MLB Stats API 및 Savant CSV를 호출해 검증한 결과 다음 사실이 확인되었다.

1. `players?season={year}`의 `primaryPosition`은 과거 연도를 조회해도 **현재 주 포지션**을 반환한다. (예: 이정후 `808982`는 MLB API `2024/2025/2026` 모두 `RF`지만, Savant OAA는 `2025=CF`, `2026=RF`)
2. `players?season=2026` 총 `1,632명` 중 **`1,192명`의 `currentTeam`에 `name`이 누락**되고 `id`만 내려온다.
3. `stats=season` `hitting` 응답에 트레이드 선수(`2025=76명`, `2026=70명`)가 **합산 1행 + `numTeams=2` + 최종 `team_id`**로 내려온다.
4. `arm-strength` CSV는 `arm_overall`과 `max_arm_strength`가 공존하고 `team_name="NA"`로 신뢰할 수 없다.
5. `2025/2026` 기준 `percentile-rankings`(타자 617/612, 투수 712/706, 이도류 교집합 오타니 1명), `sprint_speed`(579/567), `oaa`(256/273), `arm_strength`(395/388) **모두 `(player_id, game_year)` 단위로 중복 키 0건**이다.
6. `bat_speed`는 `2022` `0/628`, `2023` `216/614`, `2024` `214/606`, `2025` `226/617`만 값이 존재한다.

## 검토한 대안 (Options)
1. **안 A (기존 통합 유지)**: `savant_percentiles` 1개 테이블에 모든 원시 지표를 계속 병합
   - 장점: 테이블 수 적음
   - 단점: 시즌별 포지션(`CF`/`RF`), `hp_to_1b`, `fielding_runs_prevented`, `max_arm_strength` 유실; 지표 기준 변경 시 전체 재수집 필요
2. **안 B (원천 1:1 분리 + 화면용 가공 테이블 즉시 도입)**: `a*` 원천 + `b*/c*/d*` 마트 테이블 모두 생성
   - 단점: 5시즌 Savant 전체 합계가 ~1.3만 행 이하로 버퍼 풀 내 PK `LEFT JOIN` 비용이 1ms 미만인데, 동기화 배치와 불일치 위험만 증가
3. **안 C (원천 1:1 분리 + 가공 마트는 병목 실측 시점까지 지연)**
   - 장점: 원천 무결성·독립 재수집·시즌별 포지션 이력 보존 + 동기화 버그 0 + `statcast_pitches`(350~400만 행)에서만 추후 실측 근거로 `summary_*` 도입 가능

## 결정 (Decision)
**안 C**를 채택한다.

- **신규 원천 테이블**: `mlb_teams`, `savant_sprint_speed`, `savant_oaa`, `savant_arm_strength`
- **기존 테이블 보정**: `player_season_stats`에 `num_teams` 추가; `savant_percentiles`에서 미사용 통합 컬럼(`raw_sprint_speed`, `raw_oaa`, `raw_arm_strength`) 제거 (`0행` 상태에서 정리)
- **로컬 원천 아카이브**: `data/raw/{year}/`(`.gitignore`)에 원본 JSON/CSV를 선택적으로 저장해 재파싱·Golden Dataset 추출에 재사용
- **가공/서빙 계층**: Slice 2에서는 `PK LEFT JOIN`으로 즉석 조립한다. `summary_*` 마트 테이블은 Slice 3~5에서 `statcast_pitches` 실측 병목이 확인된 지점에만 도입한다.

## 검증 근거 (Evidence)
- `2025/2026` 실물 적재 결과 (`gomets_ro` 조회): `mlb_teams=30`, `players=1,923`, `player_season_stats=3,257`, `savant_percentiles=2,647`, `savant_sprint_speed=1,146`, `savant_oaa=529`, `savant_arm_strength=783`, `ingestion_checkpoints=17` (전부 `COMPLETED`, `2025` 재실행 `attempt_count=2` 멱등성 확인)
- 4개 테이블 `LEFT JOIN` `EXPLAIN FORMAT=JSON` (`player_id=808982, game_year=2025`): `query_cost=1.00`, `p`·`sp`·`o`·`a` 모두 `access_type: const`, `key: PRIMARY`, `rows_examined_per_scan: 1`, `read_cost: 0.00`
- 이정후(`808982`) 조회 실측: `2025` → `seasonPosition="CF", outsAboveAverage=-5, armOverallMph=91.40, maxArmStrengthMph=95.70`, `2026` → `seasonPosition="RF", outsAboveAverage=-6, armOverallMph=89.50, maxArmStrengthMph=95.40`
- 영문 성(Last Name) 검색 버그 발견 및 보정: `LIKE 'Oht%'`는 `idx_players_name_en` `range`(`cost=1.71`)를 타지만 `"Shohei Ohtani"`를 놓침 → `LIKE 'Oht%' OR LIKE '% Oht%'`로 수정 (`access_type: ALL`, `1,923행`, `cost=195.05`, 소량 테이블이라 허용하며 Slice 5에서 Redis/인메모리 자동완성으로 대체 예정)

## 결과 및 영향 (Consequences)
- 테이블 수가 4개 늘어나고 Savant 프로필 조회 시 `PK` 기반 `LEFT JOIN` 3회가 추가된다.
- 기존 `V1__init.sql`은 불변 유지하며 새 타임스탬프 마이그레이션 `V20261223001600__split_savant_sources_and_add_mlb_teams.sql`로만 변경한다.
- 트레이드 선수의 이전 팀별 분할 스탯은 v1 범위 밖으로 두고 `num_teams`만 기록한다.
