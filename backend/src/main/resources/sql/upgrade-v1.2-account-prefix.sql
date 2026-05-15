-- 账号前缀规范迁移：
-- 医生账号统一为 dc + 6位数字，例如 dc000001
-- 患者账号统一为 p + 6位数字，例如 p000001
-- 管理员账号保持 admin 等原有用户名

UPDATE d_account
SET username = CONCAT('dc', LPAD(doctor_id, 6, '0'));

UPDATE p_account
SET username = CONCAT('p', LPAD(patient_id, 6, '0'));

SET @has_doctor_username_index = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'd_account'
      AND INDEX_NAME = 'uk_d_account_username'
);
SET @doctor_index_sql = IF(
    @has_doctor_username_index = 0,
    'ALTER TABLE d_account ADD UNIQUE KEY uk_d_account_username (username)',
    'SELECT 1'
);
PREPARE doctor_index_stmt FROM @doctor_index_sql;
EXECUTE doctor_index_stmt;
DEALLOCATE PREPARE doctor_index_stmt;

SET @has_patient_username_index = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'p_account'
      AND INDEX_NAME = 'uk_p_account_username'
);
SET @patient_index_sql = IF(
    @has_patient_username_index = 0,
    'ALTER TABLE p_account ADD UNIQUE KEY uk_p_account_username (username)',
    'SELECT 1'
);
PREPARE patient_index_stmt FROM @patient_index_sql;
EXECUTE patient_index_stmt;
DEALLOCATE PREPARE patient_index_stmt;
