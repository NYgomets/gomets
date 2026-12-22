# ADR-003: `statcast_pitches` PK A안 유지, 인덱스 순서 유지, `rewriteBatchedStatements` 효과 실측

- **상태**: 승인
- **작성일**: 2026-12-23
- **관련 슬라이스**: Slice 3 (`statcast_pitches` 2025 전체 시즌 실측)

## 배경 (Context)
[spec.md](../spec.md) 4절에 따라 실물 `2025` 정규시즌 전체(**`712,528행 / 2,430경기 / 2025-03-18 ~ 2025-09-28`**, `69/69청크 COMPLETED`, 오류·스킵 0)를 적재한 뒤, 오프라인 `StatcastPkBenchmark.java`(`mysql-connector-j:26.10.0`, `BATCH_SIZE=1000`)와 `gomets_ro`로 다음 4가지를 동일 조건에서 실측했다.

- **환경**: Docker MySQL `8.0.46`, `innodb_buffer_pool_size=1G` (`1073741824`), `mem_limit: 2g`, `cpus: 2.0`, `local-infile=0`
- **2025 원천 정합성 감사**:
  - `suspended_games` (`COUNT(DISTINCT game_date) > 1` per `game_pk`): **`0`**
  - `null_pitch_type` (`automatic_ball`/`automatic_strike`/고의사구 보존): **`2,619`**
  - `null_bat_speed`: **`382,106`** (비-스윙·번트 등)
  - `non_R_game_type`: **`0`**
  - `players` 미매칭(`batter_id` / `pitcher_id`): **`0 / 0`**

## 실측 결과 (Evidence)

### 1. 배치 INSERT 처리량 (`StatcastPkBenchmark.java`, 2025 실물 데이터)
| 실험 조건 | 행 수 | 소요 시간 | 처리량 | 비고 |
|---|---:|---:|---:|---|
| A안 정렬, `rewriteBatchedStatements=false` | 50,000 | 27.16 s | 1,841 rows/s | 기준선 |
| A안 정렬, `rewriteBatchedStatements=true` | 50,000 | 3.24 s | 15,442 rows/s | **8.38× 빠름** |
| A안 비정렬(shuffle), `rewrite=true` | 712,528 | 51.42 s | 13,858 rows/s | B-tree 랜덤 분할 발생 |
| **A안 PK 정렬, `rewrite=true`** | 712,528 | **41.20 s** | **17,292 rows/s** | 비정렬 대비 **24.8% 빠름** |
| B안 PK 정렬, `rewrite=true` | 712,528 | 41.51 s | 17,164 rows/s | A안과 사실상 동일 (0.7% 차) |

> **실물 HTTP 백필 관찰**: `2025` 라이브 수집 시 `rewrite=false`와 `rewrite=true` 모두 13k행 청크가 `~30~40초` 걸렸다. 즉 초기 온라인 백필 병목은 MySQL이 아니라 **Baseball Savant HTTP CSV 응답 시간(~25~30초/9MB)**이며, `rewriteBatchedStatements=true`는 **재파싱·리플레이·테스트·대량 적재** 구간에서 8배 이상 효과를 낸다.

### 2. 저장 공간 (`ANALYZE TABLE` 직후, `information_schema.PARTITIONS`)
| 설계안 | Data | Index | 1시즌 합계 | 5시즌 외삽 (×5) | `1G` 버퍼 풀 대비 |
|---|---:|---:|---:|---:|---|
| **A안**: 자연 복합 PK `(game_date, game_pk, at_bat_number, pitch_number)` | 79.72 MB | 105.08 MB | **184.80 MB** | **923.98 MB** | **수용 가능** |
| **B안**: `AUTO_INCREMENT` PK `(id, game_date)` + `UNIQUE KEY` | 85.73 MB | 128.73 MB | 214.47 MB | 1,072.34 MB | **초과 위험** |

- A안이 시즌당 **29.67 MB (-13.8%, 인덱스 -18.4%)**, 5시즌 기준 약 **148 MB** 절감.
- 참고: 라이브 적재 직후 `statcast_pitches` `p2025` 실측은 `data 75.64 MB + index 97.80 MB = 173.44 MB`.

### 3. 인덱스 컬럼 순서 & `EXPLAIN` / `Innodb_rows_read` (동일 세션 측정)
| 쿼리 / 인덱스 | `partitions` | `type` | `key_len` | `EXPLAIN rows` | 실제 `Innodb_rows_read` |
|---|---|---|---:|---:|---:|
| Q1 (최근 7일, `batter_id=808982`) / **`(batter_id, game_date, pitch_type, p_throws)`** | `p2025` | `range` | 11 | **83** | **83** |
| Q1 (최근 7일, `batter_id=808982`) / `(batter_id, pitch_type, p_throws, game_date)` | `p2025` | `ref` | 8 | 2,354 (과대추정) | 83 (ICP) |
| Q2 (`batter_id=660271`, 시즌, `FF` vs `L`) / **`(batter_id, game_date, pitch_type, p_throws)`** | `p2025` | `range` | 51 | 5,290 | **235** (`Using index condition`) |
| Q2 (`batter_id=660271`, 시즌, `FF` vs `L`) / B안 테이블 동일 인덱스 | `p2025` | `range` | 51 | 4,914 | **235** (`Using index condition`) |
| Q2 (`batter_id=660271`, 시즌, `FF` vs `L`) / `(batter_id, pitch_type, p_throws, game_date)` | `p2025` | `range` | 51 | 235 | **235** (`Using index condition`) |
| Q_PITCHER (`pitcher_id=684007`, 2025 `GROUP BY pitch_type`) | `p2025` | `range` | 11 | 3,918 | `Using index condition; Using temporary` |
| Q_ANTI (`batter_id=660271 AND game_year=2025`, `game_date` 누락) | **`p2022..pmax` 전체** | `ref` | 8 | 2,940 | 파티션 프루닝 실패 |

- Q2 `EXPLAIN FORMAT=JSON` (`statcast_pitches`): `query_cost=1323.26`, `partitions: ["p2025"]`, `used_key_parts: ["batter_id", "game_date"]`, `index_condition`으로 4개 조건 모두 푸시다운(`data_read_per_join: 19K`).
- Q1 기준 이정후(`808982`) 2025 전체 투구 수 실측: `2,354`행.

## 결정 (Decision)
1. **PK A안 유지** (스키마 변경 없음): 쓰기 속도 동등(17,292 vs 17,164 rows/s), 저장 공간 **-13.8%**(5시즌 1G 버퍼 풀 내 수용), 불필요한 대리키/`UNIQUE KEY` 제거.
2. **인덱스 순서 `idx_pitches_batter_date (batter_id, game_date, pitch_type, p_throws)` 유지** (스키마 변경 없음): Q2에서 ICP 덕분에 두 인덱스 모두 실제 `Innodb_rows_read=235`로 동일하며, 가장 빈번한 날짜 범위 단독 조회(Q1)에서는 기존 순서가 정확한 `EXPLAIN rows=83`을 제공한다.
3. **PK 오름차순 정렬 유지**: `StatcastPitchRepository`의 배치 INSERT 전 PK 정렬이 실제로 **+24.8%** 처리량 개선을 만들었다.
4. **후속 개선**: JDBC URL에 `rewriteBatchedStatements=true` 반영 권장(별도 `perf:` 커밋).
5. **조회 필수 불변식 (Slice 4)**: `analytics` 동적 스플릿 SQL은 반드시 `game_date BETWEEN ...` 조건을 포함한다 (`game_year` 단독 조건 시 전체 파티션 스캔 확정).

## 한계 및 후속 검증
- 1시즌(712,528행) 기준 측정이며, 5시즌(350~400만 행) 적재 후 `1G` dev 버퍼 풀 내 실제 캐시 적중률·지연 시간과 `summary_*` 마트 필요 여부를 Slice 5에서 재검증한다.
- 본 실험의 임시 테이블(`bench_pitches_a`, `bench_pitches_b`)은 측정 직후 삭제 완료(`SHOW TABLES`로 11개 정식 테이블만 존재 확인).
