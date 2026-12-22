-- AI 실행계획(EXPLAIN) 및 스키마 검증 전용 Read-Only 계정 초기화
CREATE USER IF NOT EXISTS 'gomets_ro'@'%' IDENTIFIED BY 'gomets_ro_dev';
GRANT SELECT, SHOW VIEW ON gomets.* TO 'gomets_ro'@'%';
FLUSH PRIVILEGES;
