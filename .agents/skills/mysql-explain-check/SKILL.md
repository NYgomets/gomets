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
