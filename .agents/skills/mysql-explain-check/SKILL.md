---
name: mysql-explain-check
description: Read-Only 계정(gomets_ro)으로 MySQL 8.0 실제 스키마, 인덱스, EXPLAIN FORMAT=JSON, Handler/InnoDB 세션 상태 카운터를 검증하는 스킬. SQL 쿼리의 인덱스 사용 여부나 성능을 주장하기 전에 반드시 실행한다.
---

# MySQL 실행계획 및 상태 카운터 검증 절차

쿼리가 파티션이나 인덱스를 탈 것이라 추측하지 말고, 실행 중인 `gomets-mysql` 컨테이너에서 직접 Read-Only로 검증한다.

## 1. 실제 테이블 스키마 및 인덱스 확인
```powershell
docker exec gomets-mysql mysql -ugomets_ro -pgomets_ro_dev gomets -e "SHOW CREATE TABLE statcast_pitches\G SHOW INDEX FROM statcast_pitches;"
```

## 2. `EXPLAIN FORMAT=JSON` 및 파티션 프루닝 확인
항상 대상 연도 파티션만 읽는지(`partitions` 항목)와 `key`, `access_type`을 확인한다:
```powershell
docker exec gomets-mysql mysql -ugomets_ro -pgomets_ro_dev gomets -e "EXPLAIN <대상_쿼리>;"
docker exec gomets-mysql mysql -ugomets_ro -pgomets_ro_dev gomets -e "EXPLAIN FORMAT=JSON <대상_쿼리>\G"
```

## 3. Handler / InnoDB 행 읽기 수 실측 (결정론적 I/O 검증)
`FLUSH STATUS` 권한 없이도 측정할 수 있도록 **동일한 MySQL 세션(`-e`)** 안에서 실행 전후 `SHOW SESSION STATUS` 카운터 차이를 구한다:
```powershell
docker exec gomets-mysql mysql -ugomets_ro -pgomets_ro_dev gomets -e "
SHOW SESSION STATUS WHERE Variable_name IN ('Handler_read_key','Handler_read_next','Handler_read_rnd_next','Innodb_rows_read','Created_tmp_tables','Created_tmp_disk_tables');
<대상_쿼리>;
SHOW SESSION STATUS WHERE Variable_name IN ('Handler_read_key','Handler_read_next','Handler_read_rnd_next','Innodb_rows_read','Created_tmp_tables','Created_tmp_disk_tables');
"
```
*(보고 시에는 반드시 전후 차이값과 실제 실행 출력 원문을 함께 제시한다.)*

## 4. 실측으로 확인된 환경 주의사항
- **Windows PowerShell 5.1 UTF-8 깨짐 방지**: SQL 파일을 컨테이너로 적용할 때 `Get-Content | docker exec -i` 파이프를 쓰면 한글 코멘트가 `??`로 손상될 수 있다. 반드시 `docker cp <파일> gomets-mysql:/tmp/<파일>` 후 컨테이너 내부에서 `mysql --default-character-set=utf8mb4 -e "SOURCE /tmp/<파일>;"`로 적용한다.
- **파티션 프루닝 필수 조건**: `statcast_pitches`는 `RANGE COLUMNS (game_date)`로 파티셔닝되어 있어 `WHERE game_year = 2025` 단독 조회 시 6개 전체 파티션(`p2022~pmax`)을 스캔한다. 실서비스 조회는 반드시 `game_date BETWEEN ...` 조건을 포함한다.
