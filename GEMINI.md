# gomets 프로젝트 규칙

## 1. 프로젝트 정체성 & 기술 스택
- **서비스**: 5년 치 MLB Statcast 투구 단위 동적 스플릿 분석, 한국어 Baseball Savant 퍼센타일 뷰어, 계약 가성비 영수증
- **기술 스택**: Java 25, Spring Boot, MySQL 8.0 (InnoDB), Redis 7, Docker Compose
- **단일 진실 공급원 (Truth Sources)**: 모든 변경은 `docs/spec.md` 및 Flyway 마이그레이션(`src/main/resources/db/migration/`)과 일치해야 하며, 스펙/설계 결정이 바뀌면 `docs/spec.md` 또는 `docs/adr/`를 먼저 갱신한다.
- **마이그레이션 네이밍**: `V1__init.sql`은 기존 초기 스키마로 불변 유지하며, 이후 새 마이그레이션은 충돌을 피하기 위해 타임스탬프 형식(`VyyyyMMddHHmmss__<설명>.sql`)으로만 추가한다.

## 2. 아키텍처 & 코드 무결성
- **모듈 경계**: `player`, `savant`, `contract`, `ingestion`, `analytics`, `common` 모듈 간 경계를 엄격히 유지하며(`web`→`persistence`, 타 모듈 `persistence` 직접 참조, 순환 참조 금지) ArchUnit `ModuleBoundaryTest`로 강제한다. (`docs/adr/adr-002-layered-module-boundaries.md`)
- **기존 코드 우선 재사용**: 새 클래스·쿼리·API를 추가하기 전에 기존 Service/Repository를 먼저 검색해 확장한다. 중복 로직, 빈 스텁(stub), 기존 흐름을 우회하는 임시 분기를 추가하지 않는다.
- **불필요한 복잡성 금지**: `docs/`에서 실측된 병목 근거가 없는 한 Kafka, Elasticsearch, 분산락 등을 미리 도입하지 않는다.

## 3. 자동 백트래킹 검증 게이트 (사용자 지시 없이 의무 수행)
- 스키마(`src/main/resources/db/migration/*.sql`), API 계약, 배치 로직, SQL 쿼리를 작성하거나 수정한 직후에는 **사용자에게 결과를 보고하기 전에 반드시 역추적(Backtracking) 검증을 선행**한다.
  1. **원시 데이터 역추적**: 실제 외부 API/CSV(타자/투수 모두)의 컬럼·NULL·단위·최대 길이와 1:1 대조한다.
  2. **접근 경로(Access Path) 역추적**: 실제 호출될 `WHERE / GROUP BY / ORDER BY` 쿼리를 대입해 파티션 프루닝과 인덱스 선두 컬럼이 실제로 작동하는지 확인한다.
  3. **변경·예외 역추적**: 트레이드, 기록 정정, 더블헤더, 중복 재실행 시 키/FK가 깨지지 않는지 확인한다.
  4. **실물 검증**: 실행 환경(Docker MySQL/테스트)이 켜져 있으면 반드시 실제 실행 출력으로 확인한다.
- 결함이 발견되면 보고 전에 즉시 수정하고, 수정한 내역과 검증 근거를 함께 제시한다.

## 4. 적대적 검증 & 실측 증빙 우선 원칙
- 설계나 최적화를 검토할 때는 단순 대안 가능 여부, 허수아비 비교 여부, Docker 리소스 상한 현실성을 먼저 점검한다.
- 현재 세션에서 실제로 실행해 확인하지 않은 채 테스트 통과, 인덱스 적용, 성능 개선을 보고하지 않는다. 모든 수치 주장은 실행 커맨드, `EXPLAIN FORMAT=JSON`, 테스트 로그 원문을 근거로만 작성한다.
- 완료 보고 시 **실측 검증 완료 항목**과 **미검증 항목**을 반드시 구분해 명시한다.

## 5. 컨텍스트 & 토큰 관리
- 작은 수직 슬라이스(Vertical Slice) 단위로 구현하고 즉시 검증한다. 큰 변경은 **스키마 → 파서/로직+불변식 테스트 → 저장/트랜잭션 → API/예외**처럼 작은 커밋/PR 단위로 나눈다.
- 구현 전에 절대 깨지면 안 되는 핵심 불변식(3~5개)과 실패 케이스를 먼저 합의하고 테스트에 반영한다.
- 슬라이스 1개가 완료되면 `docs/`를 최신화하고 `/compact` 또는 새 세션으로 컨텍스트를 정리한 뒤 다음 슬라이스로 넘어간다.
- 세부 점검 시 `.agents/skills/`의 매뉴얼(`schema-backtrack-check`, `mysql-explain-check`)을 필요 시에만 로드해 사용한다.

## 6. Git & 배포 승격 규칙 (`develop` → `main` + 릴리스 태그)
- 상세 절차는 `docs/릴리스규칙.md`를 따른다. (`woowacourse-teams/2026-shout-outz` 구조 기반)
- **브랜치**:
  - `develop`이 기본·개발(dev) 브랜치이며, `main`은 운영(prod) 배포 기준 브랜치다.
  - 작업은 `develop`에서 짧은 브랜치(`feat/*`, `fix/*`, `refactor/*`, `chore/*`, `docs/*`, `exp/*`)로 분기해 `develop`으로 병합한다. `exp/*` 실험 코드는 `develop`에 합치지 않고 실측 결과 문서/`docs/adr/`만 반영한다. (단순 문서/규칙 수정은 `develop` 직접 커밋 허용)
- **릴리스**: `develop` → `main` 머지(**Create a merge commit**, squash 금지) 한 번이 릴리스 하나이며, 병합 커밋에 SemVer 태그(`vMAJOR.MINOR.PATCH`)를 붙인다. 긴급 패치가 필요할 때만 `v*` 태그/`main`에서 `hotfix/*`를 분기해 `main` 머지(패치 태그 발급) 후 `develop`에 역머지/체리픽한다.
- **커밋 메시지**: `feat:`, `fix:`, `perf:`, `test:`, `refactor:`, `docs:`, `chore:` 접두사를 사용한다. (`perf:` 커밋에는 실측 근거 수치를 함께 기록한다.)
- **불변·시크릿 규칙**: 적용된 Flyway `V*.sql` 파일은 수정하지 않고 새 타임스탬프 버전으로만 추가한다. `.env`, `.env.*`(`.env.example` 제외), 운영 시크릿, 대용량 원시 CSV(`data/`), DB 덤프(`dump.sql`, `*.sql.gz`)는 절대 커밋하지 않는다.
