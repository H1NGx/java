USE emr;
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS nurses (
    nurse_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    age INT,
    gender VARCHAR(10),
    contact VARCHAR(100),
    id_card VARCHAR(18),
    CONSTRAINT fk_nurses_department FOREIGN KEY (department_id) REFERENCES department(department_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS n_account (
    account_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nurse_id BIGINT NOT NULL UNIQUE,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    login_status VARCHAR(20) DEFAULT '未登录',
    CONSTRAINT fk_n_account_nurse FOREIGN KEY (nurse_id) REFERENCES nurses(nurse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS doctor_nurse_relations (
    relation_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    doctor_id BIGINT NOT NULL,
    nurse_id BIGINT NOT NULL,
    UNIQUE KEY uk_doctor_nurse (doctor_id, nurse_id),
    CONSTRAINT fk_dnr_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id),
    CONSTRAINT fk_dnr_nurse FOREIGN KEY (nurse_id) REFERENCES nurses(nurse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET @pickup_nurse_col := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'medication_orders' AND column_name = 'pickup_nurse_id'
);
SET @ddl := IF(@pickup_nurse_col = 0, 'ALTER TABLE medication_orders ADD COLUMN pickup_nurse_id BIGINT NULL', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @pickup_time_col := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'medication_orders' AND column_name = 'pickup_time'
);
SET @ddl := IF(@pickup_time_col = 0, 'ALTER TABLE medication_orders ADD COLUMN pickup_time DATETIME NULL', 'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS check_in_records (
    check_in_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    appointment_id BIGINT NOT NULL UNIQUE,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    nurse_id BIGINT NOT NULL,
    check_in_date DATE NOT NULL,
    sequence_no INT NOT NULL,
    check_in_time DATETIME NOT NULL,
    status VARCHAR(20) DEFAULT '已签到',
    UNIQUE KEY uk_check_in_sequence (doctor_id, check_in_date, sequence_no),
    CONSTRAINT fk_check_in_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(appointment_id),
    CONSTRAINT fk_check_in_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    CONSTRAINT fk_check_in_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id),
    CONSTRAINT fk_check_in_nurse FOREIGN KEY (nurse_id) REFERENCES nurses(nurse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS admission_nurse_relations (
    relation_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    admission_id BIGINT NOT NULL,
    nurse_id BIGINT NOT NULL,
    assigned_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(20) DEFAULT '在护',
    UNIQUE KEY uk_admission_nurse (admission_id, nurse_id),
    CONSTRAINT fk_anr_admission FOREIGN KEY (admission_id) REFERENCES admission_records(admission_id),
    CONSTRAINT fk_anr_nurse FOREIGN KEY (nurse_id) REFERENCES nurses(nurse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS nursing_records (
    record_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    admission_id BIGINT NOT NULL,
    nurse_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    care_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    vital_signs VARCHAR(200),
    content VARCHAR(1000) NOT NULL,
    CONSTRAINT fk_nursing_admission FOREIGN KEY (admission_id) REFERENCES admission_records(admission_id),
    CONSTRAINT fk_nursing_nurse FOREIGN KEY (nurse_id) REFERENCES nurses(nurse_id),
    CONSTRAINT fk_nursing_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO nurses (nurse_id, department_id, name, age, gender, contact, id_card) VALUES
(1, 1, '许敏', 29, '女', '18800010001', '510101199701010001'),
(2, 2, '陈洁', 31, '女', '18800010002', '510101199501010002'),
(3, 3, '周宁', 28, '男', '18800010003', '510101199801010003'),
(4, 4, '林晓', 30, '女', '18800010004', '510101199601010004'),
(5, 5, '赵晴', 27, '女', '18800010005', '510101199901010005'),
(6, 6, '刘欣', 32, '女', '18800010006', '510101199401010006'),
(7, 7, '王悦', 26, '女', '18800010007', '510101200001010007'),
(8, 8, '孙静', 33, '女', '18800010008', '510101199301010008'),
(9, 9, '李洋', 29, '男', '18800010009', '510101199701010009'),
(10, 10, '吴佳', 30, '女', '18800010010', '510101199601010010'),
(11, 11, '郑蕾', 34, '女', '18800010011', '510101199201010011'),
(12, 12, '冯琪', 28, '女', '18800010012', '510101199801010012'),
(13, 13, '马琳', 31, '女', '18800010013', '510101199501010013'),
(14, 14, '朱航', 29, '男', '18800010014', '510101199701010014'),
(15, 15, '何雨', 27, '女', '18800010015', '510101199901010015'),
(16, 16, '高慧', 35, '女', '18800010016', '510101199101010016'),
(17, 17, '罗晨', 30, '男', '18800010017', '510101199601010017'),
(18, 18, '梁雪', 28, '女', '18800010018', '510101199801010018'),
(19, 19, '宋菲', 32, '女', '18800010019', '510101199401010019'),
(20, 20, '谢安', 33, '男', '18800010020', '510101199301010020');

INSERT IGNORE INTO n_account (account_id, nurse_id, username, password, login_status) VALUES
(1, 1, 'nur000001', '123456', '未登录'),
(2, 2, 'nur000002', '123456', '未登录'),
(3, 3, 'nur000003', '123456', '未登录'),
(4, 4, 'nur000004', '123456', '未登录'),
(5, 5, 'nur000005', '123456', '未登录'),
(6, 6, 'nur000006', '123456', '未登录'),
(7, 7, 'nur000007', '123456', '未登录'),
(8, 8, 'nur000008', '123456', '未登录'),
(9, 9, 'nur000009', '123456', '未登录'),
(10, 10, 'nur000010', '123456', '未登录'),
(11, 11, 'nur000011', '123456', '未登录'),
(12, 12, 'nur000012', '123456', '未登录'),
(13, 13, 'nur000013', '123456', '未登录'),
(14, 14, 'nur000014', '123456', '未登录'),
(15, 15, 'nur000015', '123456', '未登录'),
(16, 16, 'nur000016', '123456', '未登录'),
(17, 17, 'nur000017', '123456', '未登录'),
(18, 18, 'nur000018', '123456', '未登录'),
(19, 19, 'nur000019', '123456', '未登录'),
(20, 20, 'nur000020', '123456', '未登录');

INSERT IGNORE INTO doctor_nurse_relations (doctor_id, nurse_id)
SELECT d.doctor_id, n.nurse_id
FROM doctors d
JOIN nurses n ON n.department_id = d.department_id;

INSERT IGNORE INTO admission_nurse_relations (admission_id, nurse_id, assigned_at, status)
SELECT DISTINCT ar.admission_id, n.nurse_id, NOW(), '在护'
FROM admission_records ar
JOIN medical_records mr ON mr.admission_id = ar.admission_id
JOIN doctors d ON d.doctor_id = mr.doctor_id
JOIN nurses n ON n.department_id = d.department_id
WHERE ar.discharge_date IS NULL AND ar.status IN ('住院中', 'ADMITTED');

SET FOREIGN_KEY_CHECKS = 1;
