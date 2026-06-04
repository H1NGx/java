-- ============================================
-- final-database.sql
-- One-shot database setup for the EMR project.
-- Usage: mysql -uroot -p123456 --default-character-set=utf8mb4 < backend/src/main/resources/sql/final-database.sql
-- ============================================

-- ============================================
-- 电子医疗记录系统 (EMRS) MySQL 初始化脚本
-- 数据来源：原项目 health.sql，结构兼容当前 Spring Boot 3 + MyBatis Plus 代码
-- ============================================

CREATE DATABASE IF NOT EXISTS emr DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE emr;
SET NAMES utf8mb4;
SET SESSION sql_mode = '';
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS order_detail;
DROP TABLE IF EXISTS nursing_records;
DROP TABLE IF EXISTS admission_nurse_relations;
DROP TABLE IF EXISTS medical_records;
DROP TABLE IF EXISTS medication_orders;
DROP TABLE IF EXISTS check_in_records;
DROP TABLE IF EXISTS appointments_cancelled;
DROP TABLE IF EXISTS appointments;
DROP TABLE IF EXISTS admission_records;
DROP TABLE IF EXISTS doctor_nurse_relations;
DROP TABLE IF EXISTS d_account;
DROP TABLE IF EXISTS n_account;
DROP TABLE IF EXISTS p_account;
DROP TABLE IF EXISTS admin_account;
DROP TABLE IF EXISTS doctors;
DROP TABLE IF EXISTS nurses;
DROP TABLE IF EXISTS patients;
DROP TABLE IF EXISTS wards;
DROP TABLE IF EXISTS medications;
DROP TABLE IF EXISTS pharmacies;
DROP TABLE IF EXISTS department;

SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE department (
    department_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    location VARCHAR(100),
    contact VARCHAR(100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE wards (
    ward_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    type VARCHAR(100) NOT NULL,
    location VARCHAR(100),
    total_capacity INT DEFAULT 10,
    available_beds INT DEFAULT 10,
    cost DECIMAL(10,2) DEFAULT 0.00
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE patients (
    patient_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    age INT,
    gender VARCHAR(10),
    contact VARCHAR(100),
    id_card VARCHAR(18)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE medications (
    medication_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    price DECIMAL(10,2) DEFAULT 0.00,
    stock INT DEFAULT 0,
    specification VARCHAR(100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE pharmacies (
    pharmacy_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    location VARCHAR(100),
    contact VARCHAR(100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE doctors (
    doctor_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT,
    name VARCHAR(100) NOT NULL,
    age INT,
    gender VARCHAR(10),
    contact VARCHAR(100),
    id_card VARCHAR(18),
    CONSTRAINT fk_doctors_department FOREIGN KEY (department_id) REFERENCES department(department_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE nurses (
    nurse_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    age INT,
    gender VARCHAR(10),
    contact VARCHAR(100),
    id_card VARCHAR(18),
    CONSTRAINT fk_nurses_department FOREIGN KEY (department_id) REFERENCES department(department_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE admission_records (
    admission_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    ward_id BIGINT,
    appointment_id BIGINT,
    admission_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    discharge_date DATETIME,
    admission_reason VARCHAR(500),
    status VARCHAR(20) DEFAULT '住院中',
    CONSTRAINT fk_admission_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    CONSTRAINT fk_admission_ward FOREIGN KEY (ward_id) REFERENCES wards(ward_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE appointments (
    appointment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    department_id BIGINT,
    appointment_date DATETIME NOT NULL,
    status VARCHAR(20) DEFAULT '待就诊',
    CONSTRAINT fk_appointment_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    CONSTRAINT fk_appointment_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id),
    CONSTRAINT fk_appointment_department FOREIGN KEY (department_id) REFERENCES department(department_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE appointments_cancelled (
    appointment_id BIGINT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    department_name VARCHAR(100),
    doctor_name VARCHAR(100),
    location VARCHAR(200),
    appointment_date DATETIME,
    status VARCHAR(20) DEFAULT '已取消'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE d_account (
    account_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    doctor_id BIGINT NOT NULL UNIQUE,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    login_status VARCHAR(20) DEFAULT '未登录',
    CONSTRAINT fk_d_account_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE n_account (
    account_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nurse_id BIGINT NOT NULL UNIQUE,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    login_status VARCHAR(20) DEFAULT '未登录',
    CONSTRAINT fk_n_account_nurse FOREIGN KEY (nurse_id) REFERENCES nurses(nurse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE p_account (
    account_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL UNIQUE,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    login_status VARCHAR(20) DEFAULT '未登录',
    CONSTRAINT fk_p_account_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE doctor_nurse_relations (
    relation_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    doctor_id BIGINT NOT NULL,
    nurse_id BIGINT NOT NULL,
    UNIQUE KEY uk_doctor_nurse (doctor_id, nurse_id),
    CONSTRAINT fk_dnr_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id),
    CONSTRAINT fk_dnr_nurse FOREIGN KEY (nurse_id) REFERENCES nurses(nurse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE admin_account (
    account_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    name VARCHAR(100) NOT NULL,
    login_status VARCHAR(20) DEFAULT '未登录'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE medication_orders (
    order_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    department_id BIGINT,
    pharmacy_id BIGINT,
    appointment_id BIGINT,
    medical_record_id BIGINT,
    order_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    order_price DECIMAL(10,2) DEFAULT 0.00,
    total_price DECIMAL(10,2) DEFAULT 0.00,
    status VARCHAR(20) DEFAULT '待取药',
    pickup_status VARCHAR(20) DEFAULT '未取药',
    pickup_nurse_id BIGINT,
    pickup_time DATETIME,
    CONSTRAINT fk_order_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    CONSTRAINT fk_order_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id),
    CONSTRAINT fk_order_department FOREIGN KEY (department_id) REFERENCES department(department_id),
    CONSTRAINT fk_order_pharmacy FOREIGN KEY (pharmacy_id) REFERENCES pharmacies(pharmacy_id),
    CONSTRAINT fk_order_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(appointment_id),
    CONSTRAINT fk_order_pickup_nurse FOREIGN KEY (pickup_nurse_id) REFERENCES nurses(nurse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE medical_records (
    record_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    appointment_id BIGINT,
    record_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    diagnosis VARCHAR(500),
    treatment_plan VARCHAR(1000),
    prescription_content VARCHAR(1000),
    admission_id BIGINT,
    status VARCHAR(20) DEFAULT '已完成',
    end_at DATETIME,
    CONSTRAINT fk_record_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    CONSTRAINT fk_record_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id),
    CONSTRAINT fk_record_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(appointment_id),
    CONSTRAINT fk_record_admission FOREIGN KEY (admission_id) REFERENCES admission_records(admission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE order_detail (
    detail_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    medication_id BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    subtotal DECIMAL(10,2) DEFAULT 0.00,
    CONSTRAINT fk_detail_order FOREIGN KEY (order_id) REFERENCES medication_orders(order_id),
    CONSTRAINT fk_detail_medication FOREIGN KEY (medication_id) REFERENCES medications(medication_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE check_in_records (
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

CREATE TABLE admission_nurse_relations (
    relation_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    admission_id BIGINT NOT NULL,
    nurse_id BIGINT NOT NULL,
    assigned_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(20) DEFAULT '在护',
    UNIQUE KEY uk_admission_nurse (admission_id, nurse_id),
    CONSTRAINT fk_anr_admission FOREIGN KEY (admission_id) REFERENCES admission_records(admission_id),
    CONSTRAINT fk_anr_nurse FOREIGN KEY (nurse_id) REFERENCES nurses(nurse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE nursing_records (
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

INSERT INTO department (department_id, name, location, contact) VALUES
(1, '内科', '1号楼101室', '010-12345678'),
(2, '外科', '2号楼201室', '021-98765432'),
(3, '儿科', '3号楼301室', '020-23456789'),
(4, '眼科', '4号楼401室', '0755-87654321'),
(5, '口腔科', '5号楼501室', '028-76543210'),
(6, '皮肤科', '6号楼601室', '023-34567890'),
(7, '耳鼻喉科', '7号楼701室', '027-87654321'),
(8, '妇产科', '8号楼801室', '025-98765432'),
(9, '神经科', '9号楼901室', '0571-23456789'),
(10, '心血管科', '10号楼1001室', '0512-87654321'),
(11, '肿瘤科', '11号楼1101室', '0731-76543210'),
(12, '消化科', '12号楼1201室', '0531-34567890'),
(13, '内分泌科', '13号楼1301室', '0592-87654321'),
(14, '中医科', '14号楼1401室', '0532-98765432'),
(15, '急诊科', '15号楼1501室', '0451-23456789'),
(16, '康复科', '16号楼1601室', '029-87654321'),
(17, '放射科', '17号楼1701室', '0551-76543210'),
(18, '检验科', '18号楼1801室', '0591-34567890'),
(19, '药剂科', '19号楼1901室', '0791-87654321'),
(20, '床位服务部', '20号楼2001室', '0371-98765432');

INSERT INTO wards (ward_id, type, location, total_capacity, available_beds, cost) VALUES
(1, 'A', 'Building A, Floor 1', 10, 10, 1000),
(2, 'B', 'Building A, Floor 1', 8, 8, 800),
(3, 'C', 'Building A, Floor 2', 12, 12, 1200),
(4, 'D', 'Building A, Floor 2', 6, 6, 600),
(5, 'E', 'Building B, Floor 1', 15, 15, 1500),
(6, 'F', 'Building B, Floor 1', 8, 8, 800),
(7, 'G', 'Building B, Floor 2', 10, 10, 1000),
(8, 'H', 'Building B, Floor 2', 12, 12, 1200),
(9, 'I', 'Building C, Floor 1', 10, 10, 1000),
(10, 'J', 'Building C, Floor 1', 6, 6, 600),
(11, 'K', 'Building C, Floor 2', 12, 12, 1200),
(12, 'L', 'Building C, Floor 2', 8, 8, 800),
(13, 'M', 'Building D, Floor 1', 15, 15, 1500),
(14, 'N', 'Building D, Floor 1', 10, 10, 1000),
(15, 'O', 'Building D, Floor 2', 8, 8, 800),
(16, 'P', 'Building D, Floor 2', 12, 12, 1200),
(17, 'Q', 'Building E, Floor 1', 8, 8, 800),
(18, 'R', 'Building E, Floor 1', 10, 10, 1000),
(19, 'S', 'Building E, Floor 2', 6, 6, 600),
(20, 'T', 'Building E, Floor 2', 12, 12, 1200);

INSERT INTO patients (patient_id, name, age, gender, contact, id_card) VALUES
(1, '张三', 25, '男', '13512345678', '310101199001010011'),
(2, '李四', 30, '女', '13812345678', '310101198801010022'),
(3, '王五', 35, '男', '13912345678', '310101198301010033'),
(4, '赵六', 40, '女', '13612345678', '310101197801010044'),
(5, '刘七', 45, '男', '13712345678', '310101197301010055'),
(6, '陈八', 50, '女', '13812345678', '310101196801010066'),
(7, '周九', 55, '男', '18112345678', '310101196301010077'),
(8, '钱十', 60, '女', '18212345678', '310101195801010088'),
(9, '孙十一', 65, '男', '18312345678', '310101195301010099'),
(10, '吴十二', 70, '女', '18512345678', '310101194801010010'),
(11, '郑十三', 75, '男', '18612345678', '310101194301010011'),
(12, '冯十四', 80, '女', '18712345678', '310101193801010012'),
(13, '陈十五', 85, '男', '18812345678', '310101193301010013'),
(14, '林十六', 90, '女', '18912345678', '310101192801010014'),
(15, '秦十七', 95, '男', '19012345678', '310101192301010015'),
(16, '刘十八', 100, '女', '19112345678', '310101191801010016'),
(17, '彭十九', 105, '男', '19212345678', '310101191301010017'),
(18, '韩二十', 110, '女', '19312345678', '310101190801010018'),
(19, '钟二十一', 115, '男', '19412345678', '310101190301010019'),
(20, '唐二十二', 120, '女', '19512345678', '310101189801010020');

INSERT INTO medications (medication_id, name, price, stock, specification) VALUES
(1, 'Aspirin', 10.50, 93, NULL),
(2, 'Paracetamol', 8.20, 143, NULL),
(3, 'Ibuprofen', 12.00, 75, NULL),
(4, 'Loratadine', 15.75, 115, NULL),
(5, 'Amoxicillin', 25.30, 87, NULL),
(6, 'Cetirizine', 9.80, 195, NULL),
(7, 'Omeprazole', 18.50, 105, NULL),
(8, 'Prednisone', 20.00, 68, NULL),
(9, 'Metformin', 14.25, 175, NULL),
(10, 'Simvastatin', 16.80, 142, NULL),
(11, 'Propranolol', 12.30, 97, NULL),
(12, 'Lisinopril', 11.50, 116, NULL),
(13, 'Atorvastatin', 17.00, 79, NULL),
(14, 'Ciprofloxacin', 22.75, 95, NULL),
(15, 'Metoprolol', 13.90, 143, NULL),
(16, 'Escitalopram', 19.20, 83, NULL),
(17, 'Losartan', 16.50, 101, NULL),
(18, 'Fluoxetine', 15.00, 67, NULL),
(19, 'Warfarin', 18.25, 195, NULL),
(20, 'Amlodipine', 14.80, 175, NULL);

INSERT INTO pharmacies (pharmacy_id, name, location, contact) VALUES
(1, '药房一', '门诊大楼A区一楼', '010-12345678'),
(2, '药房二', '门诊大楼A区一楼', '021-98765432'),
(3, '药房三', '门诊大楼B区一楼', '020-13579246'),
(4, '药房四', '门诊大楼B区一楼', '0755-24681357'),
(5, '药房五', '门诊大楼B区一楼', '023-36985214'),
(6, '药房六', '门诊大楼B区一楼', '022-75395142'),
(7, '药房七', '门诊大楼B区一楼', '028-62481739'),
(8, '药房八', '门诊大楼B区一楼', '0571-95175362'),
(9, '药房九', '门诊大楼B区一楼', '025-36987451'),
(10, '药房十', '门诊大楼B区一楼', '0531-85296374'),
(11, '药房十一', '门诊大楼C区一楼', '0512-48756139'),
(12, '药房十二', '门诊大楼C区一楼', '0731-96874521'),
(13, '药房十三', '门诊大楼C区一楼', '024-35795174'),
(14, '药房十四', '门诊大楼C区一楼', '0532-74125896'),
(15, '药房十五', '门诊大楼C区一楼', '029-15948762'),
(16, '药房十六', '门诊大楼C区一楼', '0592-75395148'),
(17, '药房十七', '门诊大楼A区一楼', '0371-48759632'),
(18, '药房十八', '门诊大楼A区一楼', '0451-96385274'),
(19, '药房十九', '门诊大楼A区一楼', '0771-85274196'),
(20, '药房二十', '门诊大楼A区一楼', '0591-36987452');

INSERT INTO doctors (doctor_id, department_id, name, age, gender, contact, id_card) VALUES
(1, 1, '张雷', 32, '男', '13888888888', '110101198001010011'),
(2, 2, '李凡', 28, '女', '13999999999', '120101198201020022'),
(3, 3, '王洛', 36, '男', '13666666666', '130101197901030033'),
(4, 4, '赵尘', 27, '女', '13777777777', '140101198501040044'),
(5, 5, '胡磊', 40, '男', '13333333333', '150101198301050055'),
(6, 6, '黄志杰', 31, '女', '13555555555', '210101198701060066'),
(7, 7, '孙启发', 29, '男', '13888888888', '220101199001070077'),
(8, 8, '周瑞雪', 35, '女', '13999999999', '230101197601080088'),
(9, 9, '吴思', 26, '男', '13666666666', '310101198401090099'),
(10, 10, '郑中', 30, '女', '13777777777', '320101198201010010'),
(11, 11, '王雷', 33, '男', '13333333333', '330101198301020021'),
(12, 12, '赵凯', 24, '女', '13555555555', '340101199001030032'),
(13, 13, '陈陆', 42, '男', '13888888888', '350101197901040043'),
(14, 14, '岑千雪', 23, '女', '13999999999', '360101198501050054'),
(15, 15, '杜杰', 38, '男', '13666666666', '370101198301060065'),
(16, 16, '米瑞', 27, '女', '13777777777', '410101198701070076'),
(17, 17, '王洋', 25, '男', '13333333333', '420101199001080087'),
(18, 18, '赵明', 29, '女', '13999999999', '430101197601090098'),
(19, 19, '谢思', 22, '男', '13666666666', '440101198401010010'),
(20, 20, '欧阳段', 39, '女', '13777777777', '450101198201020021'),
(21, 1, '陈明', 35, '男', '13900000001', '110101198501010121'),
(22, 1, '林静', 31, '女', '13900000002', '110101198601010122'),
(23, 1, '黄伟', 42, '男', '13900000003', '110101197901010123'),
(24, 1, '周婷', 29, '女', '13900000004', '110101199001010124'),
(25, 2, '吴强', 33, '男', '13900000005', '120101198001020125'),
(26, 2, '郑琳', 28, '女', '13900000006', '120101198501020126'),
(27, 2, '王海', 37, '男', '13900000007', '120101197801020127'),
(28, 2, '刘芳', 26, '女', '13900000008', '120101199501020128'),
(29, 3, '杨阳', 40, '男', '13900000009', '130101198201030129'),
(30, 3, '朱敏', 34, '女', '13900000010', '130101198601030130'),
(31, 3, '徐杰', 29, '男', '13900000011', '130101199101030131'),
(32, 3, '孙莉', 32, '女', '13900000012', '130101198801030132'),
(33, 4, '马超', 38, '男', '13900000013', '140101198001040133'),
(34, 4, '郭倩', 27, '女', '13900000014', '140101199301040134'),
(35, 4, '何勇', 41, '男', '13900000015', '140101197901040135'),
(36, 4, '高雪', 30, '女', '13900000016', '140101199001040136'),
(37, 5, '罗军', 36, '男', '13900000017', '150101198201050137'),
(38, 5, '梁艳', 29, '女', '13900000018', '150101199101050138'),
(39, 5, '宋健', 43, '男', '13900000019', '150101197801050139'),
(40, 5, '谢娟', 31, '女', '13900000020', '150101198901050140'),
(41, 6, '唐波', 34, '男', '13900000021', '210101198301060141'),
(42, 6, '韩梅', 28, '女', '13900000022', '210101199201060142'),
(43, 6, '曹刚', 39, '男', '13900000023', '210101198101060143'),
(44, 6, '许婷', 33, '女', '13900000024', '210101198701060144'),
(45, 7, '邓华', 37, '男', '13900000025', '220101198401070145'),
(46, 7, '蔡琳', 30, '女', '13900000026', '220101199001070146'),
(47, 7, '彭伟', 42, '男', '13900000027', '220101197901070147'),
(48, 7, '苏静', 26, '女', '13900000028', '220101199501070148'),
(49, 8, '崔强', 35, '男', '13900000029', '230101198501080149'),
(50, 8, '范敏', 32, '女', '13900000030', '230101198801080150'),
(51, 8, '方杰', 40, '男', '13900000031', '230101198001080151'),
(52, 8, '康丽', 29, '女', '13900000032', '230101199101080152'),
(53, 9, '史军', 38, '男', '13900000033', '310101198601090153'),
(54, 9, '顾芳', 27, '女', '13900000034', '310101199301090154'),
(55, 9, '姜涛', 41, '男', '13900000035', '310101197901090155'),
(56, 9, '孟雪', 31, '女', '13900000036', '310101198901090156'),
(57, 10, '秦明', 36, '男', '13900000037', '320101198701100157'),
(58, 10, '薛艳', 33, '女', '13900000038', '320101198901100158'),
(59, 10, '雷刚', 39, '男', '13900000039', '320101198101100159'),
(60, 10, '侯婷', 28, '女', '13900000040', '320101199201100160'),
(61, 11, '白峰', 37, '男', '13900000041', '330101198301110161'),
(62, 11, '潘琳', 30, '女', '13900000042', '330101199001110162'),
(63, 11, '江华', 43, '男', '13900000043', '330101197901110163'),
(64, 11, '田静', 26, '女', '13900000044', '330101199501110164'),
(65, 12, '汪洋', 34, '男', '13900000045', '340101198501120165'),
(66, 12, '陆敏', 32, '女', '13900000046', '340101198801120166'),
(67, 12, '金伟', 40, '男', '13900000047', '340101198001120167'),
(68, 12, '丁丽', 29, '女', '13900000048', '340101199101120168'),
(69, 13, '钟杰', 38, '男', '13900000049', '350101198601130169'),
(70, 13, '龚芳', 27, '女', '13900000050', '350101199301130170'),
(71, 13, '严涛', 41, '男', '13900000051', '350101197901130171'),
(72, 13, '郝雪', 31, '女', '13900000052', '350101198901130172'),
(73, 14, '龙明', 36, '男', '13900000053', '360101198701140173'),
(74, 14, '石艳', 33, '女', '13900000054', '360101198901140174'),
(75, 14, '熊刚', 39, '男', '13900000055', '360101198101140175'),
(76, 14, '万婷', 28, '女', '13900000056', '360101199201140176'),
(77, 15, '段峰', 37, '男', '13900000057', '370101198301150177'),
(78, 15, '陶琳', 30, '女', '13900000058', '370101199001150178'),
(79, 15, '毛华', 43, '男', '13900000059', '370101197901150179'),
(80, 15, '尹静', 26, '女', '13900000060', '370101199501150180'),
(81, 16, '黎洋', 34, '男', '13900000061', '410101198501160181'),
(82, 16, '贺敏', 32, '女', '13900000062', '410101198801160182'),
(83, 16, '倪伟', 40, '男', '13900000063', '410101198001160183'),
(84, 16, '文丽', 29, '女', '13900000064', '410101199101160184'),
(85, 17, '廖杰', 38, '男', '13900000065', '420101198601170185'),
(86, 17, '夏芳', 27, '女', '13900000066', '420101199301170186'),
(87, 17, '谭涛', 41, '男', '13900000067', '420101197901170187'),
(88, 17, '邹雪', 31, '女', '13900000068', '420101198901170188'),
(89, 18, '任明', 36, '男', '13900000069', '430101198701180189'),
(90, 18, '卢艳', 33, '女', '13900000070', '430101198901180190'),
(91, 18, '蒋刚', 39, '男', '13900000071', '430101198101180191'),
(92, 18, '沈婷', 28, '女', '13900000072', '430101199201180192'),
(93, 19, '魏峰', 37, '男', '13900000073', '440101198301190193'),
(94, 19, '吕琳', 30, '女', '13900000074', '440101199001190194'),
(95, 19, '程华', 43, '男', '13900000075', '440101197901190195'),
(96, 19, '戴静', 26, '女', '13900000076', '440101199501190196'),
(97, 20, '范洋', 34, '男', '13900000077', '450101198501200197'),
(98, 20, '彭敏', 32, '女', '13900000078', '450101198801200198'),
(99, 20, '苏伟', 40, '男', '13900000079', '450101198001200199'),
(100, 20, '贾丽', 29, '女', '13900000080', '450101199101200200');

INSERT INTO admission_records (admission_id, patient_id, ward_id, appointment_id, admission_date, discharge_date, admission_reason, status) VALUES
(1, 4, 4, NULL, '2026-09-04 00:00:00', '2026-09-24 00:00:00', NULL, '已出院'),
(2, 10, 4, NULL, '2026-10-01 00:00:00', '2026-10-06 00:00:00', NULL, '已出院'),
(3, 15, 17, NULL, '2026-10-02 00:00:00', '2026-10-09 00:00:00', NULL, '已出院'),
(4, 9, 6, NULL, '2026-10-03 00:00:00', '2026-10-11 00:00:00', NULL, '已出院'),
(5, 2, 1, NULL, '2026-10-04 00:00:00', '2026-10-09 00:00:00', NULL, '已出院'),
(6, 7, 8, NULL, '2026-10-05 00:00:00', '2026-10-11 00:00:00', NULL, '已出院'),
(7, 13, 20, NULL, '2026-10-06 00:00:00', '2026-10-14 00:00:00', NULL, '已出院'),
(8, 4, 1, NULL, '2026-10-07 00:00:00', '2026-10-14 00:00:00', NULL, '已出院'),
(9, 11, 15, NULL, '2026-10-08 00:00:00', '2026-10-15 00:00:00', NULL, '已出院'),
(10, 18, 2, NULL, '2026-10-09 00:00:00', '2026-10-16 00:00:00', NULL, '已出院'),
(11, 3, 12, NULL, '2026-10-10 00:00:00', '2026-10-17 00:00:00', NULL, '已出院'),
(12, 8, 13, NULL, '2026-10-11 00:00:00', '2026-10-19 00:00:00', NULL, '已出院'),
(13, 1, 11, NULL, '2026-10-12 00:00:00', '2026-10-16 00:00:00', NULL, '已出院'),
(14, 6, 5, NULL, '2026-10-13 00:00:00', '2026-10-20 00:00:00', NULL, '已出院'),
(15, 14, 9, NULL, '2026-10-14 00:00:00', '2026-10-21 00:00:00', NULL, '已出院'),
(16, 16, 19, NULL, '2026-10-15 00:00:00', '2026-10-22 00:00:00', NULL, '已出院'),
(17, 12, 14, NULL, '2026-10-16 00:00:00', '2026-10-20 00:00:00', NULL, '已出院'),
(18, 1, 7, NULL, '2026-10-17 00:00:00', '2026-10-21 00:00:00', NULL, '已出院'),
(19, 19, 3, NULL, '2026-10-18 00:00:00', '2026-10-25 00:00:00', NULL, '已出院'),
(20, 17, 10, NULL, '2026-10-19 00:00:00', '2026-10-26 00:00:00', NULL, '已出院'),
(21, 10, 11, NULL, '2026-10-20 00:00:00', '2026-10-27 00:00:00', NULL, '已出院'),
(22, 5, 9, NULL, '2026-10-21 00:00:00', '2026-10-27 00:00:00', NULL, '已出院'),
(23, 1, 1, NULL, '2026-10-22 00:00:00', '2026-10-26 00:00:00', NULL, '已出院'),
(24, 11, 18, NULL, '2026-10-23 00:00:00', '2026-10-30 00:00:00', NULL, '已出院'),
(25, 8, 7, NULL, '2026-10-24 00:00:00', '2026-10-31 00:00:00', NULL, '已出院'),
(26, 2, 15, NULL, '2026-10-25 00:00:00', '2026-10-30 00:00:00', NULL, '已出院'),
(27, 14, 4, NULL, '2026-10-26 00:00:00', '2026-11-01 00:00:00', NULL, '已出院'),
(28, 17, 12, NULL, '2026-10-27 00:00:00', '2026-11-03 00:00:00', NULL, '已出院'),
(29, 6, 19, NULL, '2026-10-28 00:00:00', '2026-11-04 00:00:00', NULL, '已出院'),
(30, 13, 14, NULL, '2026-10-29 00:00:00', '2026-11-02 00:00:00', NULL, '已出院'),
(31, 1, 2, NULL, '2026-10-30 00:00:00', '2026-11-04 00:00:00', NULL, '已出院'),
(32, 8, 13, NULL, '2026-10-31 00:00:00', '2026-11-08 00:00:00', NULL, '已出院'),
(33, 16, 11, NULL, '2026-11-01 00:00:00', '2026-11-08 00:00:00', NULL, '已出院'),
(34, 12, 5, NULL, '2026-11-02 00:00:00', '2026-11-09 00:00:00', NULL, '已出院'),
(35, 1, 20, NULL, '2026-11-03 00:00:00', '2026-11-07 00:00:00', NULL, '已出院'),
(36, 19, 16, NULL, '2026-11-04 00:00:00', '2026-11-12 00:00:00', NULL, '已出院'),
(37, 10, 8, NULL, '2026-11-05 00:00:00', '2026-11-12 00:00:00', NULL, '已出院'),
(38, 5, 19, NULL, '2026-11-06 00:00:00', '2026-11-13 00:00:00', NULL, '已出院'),
(39, 2, 18, NULL, '2026-11-07 00:00:00', '2026-11-13 00:00:00', NULL, '已出院'),
(40, 13, 4, NULL, '2026-11-08 00:00:00', '2026-11-13 00:00:00', NULL, '已出院'),
(41, 14, 3, NULL, '2026-11-09 00:00:00', '2026-11-16 00:00:00', NULL, '已出院'),
(42, 15, 5, NULL, '2026-11-10 00:00:00', '2026-11-18 00:00:00', NULL, '已出院'),
(43, 16, 7, NULL, '2026-11-11 00:00:00', '2026-11-20 00:00:00', NULL, '已出院'),
(44, 17, 9, NULL, '2026-11-12 00:00:00', '2026-11-22 00:00:00', NULL, '已出院'),
(45, 18, 11, NULL, '2026-11-13 00:00:00', '2026-11-24 00:00:00', NULL, '已出院'),
(46, 19, 13, NULL, '2026-11-14 00:00:00', '2026-11-26 00:00:00', NULL, '已出院'),
(47, 20, 15, NULL, '2026-11-15 00:00:00', '2026-11-28 00:00:00', NULL, '已出院'),
(48, 1, 17, NULL, '2026-11-16 00:00:00', '2026-11-30 00:00:00', NULL, '已出院'),
(49, 2, 19, NULL, '2026-11-17 00:00:00', '2026-12-01 00:00:00', NULL, '已出院'),
(50, 3, 1, NULL, '2026-11-18 00:00:00', '2026-12-02 00:00:00', NULL, '已出院'),
(51, 4, 2, NULL, '2026-11-19 00:00:00', '2026-11-26 00:00:00', NULL, '已出院'),
(52, 5, 4, NULL, '2026-11-20 00:00:00', '2026-11-27 00:00:00', NULL, '已出院'),
(53, 6, 6, NULL, '2026-11-21 00:00:00', '2026-11-28 00:00:00', NULL, '已出院'),
(54, 7, 8, NULL, '2026-11-22 00:00:00', '2026-11-29 00:00:00', NULL, '已出院'),
(55, 8, 10, NULL, '2026-11-23 00:00:00', '2026-11-30 00:00:00', NULL, '已出院'),
(56, 9, 12, NULL, '2026-11-24 00:00:00', '2026-12-01 00:00:00', NULL, '已出院'),
(57, 10, 14, NULL, '2026-11-25 00:00:00', '2026-12-02 00:00:00', NULL, '已出院'),
(58, 11, 16, NULL, '2026-11-26 00:00:00', '2026-12-03 00:00:00', NULL, '已出院'),
(59, 12, 18, NULL, '2026-11-27 00:00:00', '2026-12-04 00:00:00', NULL, '已出院'),
(60, 13, 20, NULL, '2026-11-28 00:00:00', '2026-12-05 00:00:00', NULL, '已出院'),
(61, 14, 3, NULL, '2026-11-29 00:00:00', '2026-12-06 00:00:00', NULL, '已出院'),
(62, 15, 5, NULL, '2026-11-30 00:00:00', '2026-12-07 00:00:00', NULL, '已出院'),
(63, 16, 7, NULL, '2026-12-01 00:00:00', '2026-12-08 00:00:00', NULL, '已出院'),
(64, 17, 9, NULL, '2026-12-02 00:00:00', '2026-12-09 00:00:00', NULL, '已出院'),
(65, 18, 11, NULL, '2026-12-03 00:00:00', '2026-12-10 00:00:00', NULL, '已出院'),
(66, 19, 13, NULL, '2026-12-04 00:00:00', '2026-12-11 00:00:00', NULL, '已出院'),
(67, 20, 15, NULL, '2026-12-05 00:00:00', '2026-12-12 00:00:00', NULL, '已出院'),
(68, 1, 17, NULL, '2026-12-06 00:00:00', '2026-12-13 00:00:00', NULL, '已出院'),
(69, 2, 19, NULL, '2026-12-07 00:00:00', '2026-12-14 00:00:00', NULL, '已出院'),
(70, 3, 1, NULL, '2026-12-08 00:00:00', '2026-12-15 00:00:00', NULL, '已出院'),
(71, 4, 2, NULL, '2026-12-09 00:00:00', '2026-12-16 00:00:00', NULL, '已出院'),
(72, 5, 4, NULL, '2026-12-10 00:00:00', '2026-12-17 00:00:00', NULL, '已出院'),
(73, 6, 6, NULL, '2026-12-11 00:00:00', '2026-12-18 00:00:00', NULL, '已出院'),
(74, 7, 8, NULL, '2026-12-12 00:00:00', '2026-12-19 00:00:00', NULL, '已出院'),
(75, 8, 10, NULL, '2026-12-13 00:00:00', '2026-12-20 00:00:00', NULL, '已出院'),
(76, 9, 12, NULL, '2026-12-14 00:00:00', '2026-12-21 00:00:00', NULL, '已出院'),
(77, 10, 14, NULL, '2026-12-15 00:00:00', '2026-12-22 00:00:00', NULL, '已出院'),
(78, 11, 16, NULL, '2026-12-16 00:00:00', '2026-12-23 00:00:00', NULL, '已出院'),
(79, 12, 18, NULL, '2026-12-17 00:00:00', '2026-12-24 00:00:00', NULL, '已出院'),
(80, 13, 20, NULL, '2026-12-18 00:00:00', '2026-12-25 00:00:00', NULL, '已出院');

INSERT INTO nurses (nurse_id, department_id, name, age, gender, contact, id_card) VALUES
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

INSERT INTO appointments (appointment_id, patient_id, doctor_id, department_id, appointment_date, status) VALUES
(1, 1, 5, 5, '2026-10-18 00:00:00', '待就诊'),
(2, 1, 1, 1, '2026-10-15 00:00:00', '待就诊'),
(7, 2, 3, 3, '2026-10-20 00:00:00', '待就诊'),
(10, 4, 2, 2, '2026-10-24 00:00:00', '待就诊'),
(13, 3, 4, 4, '2026-10-27 00:00:00', '待就诊'),
(8, 5, 1, 1, '2026-10-21 00:00:00', '待就诊'),
(6, 3, 2, 2, '2026-10-19 00:00:00', '待就诊'),
(3, 2, 4, 4, '2026-10-16 00:00:00', '待就诊'),
(11, 4, 5, 5, '2026-10-25 00:00:00', '待就诊'),
(12, 5, 3, 3, '2026-10-26 00:00:00', '待就诊'),
(4, 2, 2, 2, '2026-10-17 00:00:00', '待就诊'),
(9, 3, 5, 5, '2026-10-23 00:00:00', '待就诊'),
(14, 4, 1, 1, '2026-10-28 00:00:00', '待就诊'),
(5, 1, 3, 3, '2026-10-18 00:00:00', '待就诊'),
(15, 5, 4, 4, '2026-10-29 00:00:00', '待就诊');

INSERT INTO d_account (account_id, doctor_id, username, password, login_status) VALUES
(1, 1, 'dc000001', '123456', '未登录'),
(2, 2, 'dc000002', '654321', '未登录'),
(3, 3, 'dc000003', '987654', '未登录'),
(4, 4, 'dc000004', '456789', '未登录'),
(5, 5, 'dc000005', '123123', '未登录'),
(6, 6, 'dc000006', '321321', '未登录'),
(7, 7, 'dc000007', '654654', '未登录'),
(8, 8, 'dc000008', '987987', '未登录'),
(9, 9, 'dc000009', '111222', '未登录'),
(10, 10, 'dc000010', '333444', '未登录'),
(11, 11, 'dc000011', '555666', '未登录'),
(12, 12, 'dc000012', '777888', '未登录'),
(13, 13, 'dc000013', '999000', '未登录'),
(14, 14, 'dc000014', '123789', '未登录'),
(15, 15, 'dc000015', '456012', '未登录'),
(16, 16, 'dc000016', '789345', '未登录'),
(17, 17, 'dc000017', '112678', '未登录'),
(18, 18, 'dc000018', '345901', '未登录'),
(19, 19, 'dc000019', '678234', '未登录'),
(20, 20, 'dc000020', '901567', '未登录'),
(21, 21, 'dc000021', '100001', '未登录'),
(22, 22, 'dc000022', '100002', '未登录'),
(23, 23, 'dc000023', '100003', '未登录'),
(24, 24, 'dc000024', '100004', '未登录'),
(25, 25, 'dc000025', '100005', '未登录'),
(26, 26, 'dc000026', '100006', '未登录'),
(27, 27, 'dc000027', '100007', '未登录'),
(28, 28, 'dc000028', '100008', '未登录'),
(29, 29, 'dc000029', '100009', '未登录'),
(30, 30, 'dc000030', '100010', '未登录'),
(31, 31, 'dc000031', '100011', '未登录'),
(32, 32, 'dc000032', '100012', '未登录'),
(33, 33, 'dc000033', '100013', '未登录'),
(34, 34, 'dc000034', '100014', '未登录'),
(35, 35, 'dc000035', '100015', '未登录'),
(36, 36, 'dc000036', '100016', '未登录'),
(37, 37, 'dc000037', '100017', '未登录'),
(38, 38, 'dc000038', '100018', '未登录'),
(39, 39, 'dc000039', '100019', '未登录'),
(40, 40, 'dc000040', '100020', '未登录'),
(41, 41, 'dc000041', '100021', '未登录'),
(42, 42, 'dc000042', '100022', '未登录'),
(43, 43, 'dc000043', '100023', '未登录'),
(44, 44, 'dc000044', '100024', '未登录'),
(45, 45, 'dc000045', '100025', '未登录'),
(46, 46, 'dc000046', '100026', '未登录'),
(47, 47, 'dc000047', '100027', '未登录'),
(48, 48, 'dc000048', '100028', '未登录'),
(49, 49, 'dc000049', '100029', '未登录'),
(50, 50, 'dc000050', '100030', '未登录'),
(51, 51, 'dc000051', '100031', '未登录'),
(52, 52, 'dc000052', '100032', '未登录'),
(53, 53, 'dc000053', '100033', '未登录'),
(54, 54, 'dc000054', '100034', '未登录'),
(55, 55, 'dc000055', '100035', '未登录'),
(56, 56, 'dc000056', '100036', '未登录'),
(57, 57, 'dc000057', '100037', '未登录'),
(58, 58, 'dc000058', '100038', '未登录'),
(59, 59, 'dc000059', '100039', '未登录'),
(60, 60, 'dc000060', '100040', '未登录'),
(61, 61, 'dc000061', '100041', '未登录'),
(62, 62, 'dc000062', '100042', '未登录'),
(63, 63, 'dc000063', '100043', '未登录'),
(64, 64, 'dc000064', '100044', '未登录'),
(65, 65, 'dc000065', '100045', '未登录'),
(66, 66, 'dc000066', '100046', '未登录'),
(67, 67, 'dc000067', '100047', '未登录'),
(68, 68, 'dc000068', '100048', '未登录'),
(69, 69, 'dc000069', '100049', '未登录'),
(70, 70, 'dc000070', '100050', '未登录'),
(71, 71, 'dc000071', '100051', '未登录'),
(72, 72, 'dc000072', '100052', '未登录'),
(73, 73, 'dc000073', '100053', '未登录'),
(74, 74, 'dc000074', '100054', '未登录'),
(75, 75, 'dc000075', '100055', '未登录'),
(76, 76, 'dc000076', '100056', '未登录'),
(77, 77, 'dc000077', '100057', '未登录'),
(78, 78, 'dc000078', '100058', '未登录'),
(79, 79, 'dc000079', '100059', '未登录'),
(80, 80, 'dc000080', '100060', '未登录'),
(81, 81, 'dc000081', '100061', '未登录'),
(82, 82, 'dc000082', '100062', '未登录'),
(83, 83, 'dc000083', '100063', '未登录'),
(84, 84, 'dc000084', '100064', '未登录'),
(85, 85, 'dc000085', '100065', '未登录'),
(86, 86, 'dc000086', '100066', '未登录'),
(87, 87, 'dc000087', '100067', '未登录'),
(88, 88, 'dc000088', '100068', '未登录'),
(89, 89, 'dc000089', '100069', '未登录'),
(90, 90, 'dc000090', '100070', '未登录'),
(91, 91, 'dc000091', '100071', '未登录'),
(92, 92, 'dc000092', '100072', '未登录'),
(93, 93, 'dc000093', '100073', '未登录'),
(94, 94, 'dc000094', '100074', '未登录'),
(95, 95, 'dc000095', '100075', '未登录'),
(96, 96, 'dc000096', '100076', '未登录'),
(97, 97, 'dc000097', '100077', '未登录'),
(98, 98, 'dc000098', '100078', '未登录'),
(99, 99, 'dc000099', '100079', '未登录'),
(100, 100, 'dc000100', '100080', '未登录');

INSERT INTO n_account (account_id, nurse_id, username, password, login_status) VALUES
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

INSERT INTO doctor_nurse_relations (doctor_id, nurse_id)
SELECT doctor_id, department_id FROM doctors WHERE doctor_id <= 100;

INSERT INTO p_account (account_id, patient_id, username, password, login_status) VALUES
(1, 1, 'p000001', '123456', '未登录'),
(2, 2, 'p000002', '234567', '未登录'),
(3, 3, 'p000003', '345678', '未登录'),
(4, 4, 'p000004', '456789', '未登录'),
(5, 5, 'p000005', '567890', '未登录'),
(6, 6, 'p000006', '678901', '未登录'),
(7, 7, 'p000007', '789012', '未登录'),
(8, 8, 'p000008', '890123', '未登录'),
(9, 9, 'p000009', '901234', '未登录'),
(10, 10, 'p000010', '112345', '未登录'),
(11, 11, 'p000011', '111111', '未登录'),
(12, 12, 'p000012', '222222', '未登录'),
(13, 13, 'p000013', '333333', '未登录'),
(14, 14, 'p000014', '444444', '未登录'),
(15, 15, 'p000015', '555555', '未登录'),
(16, 16, 'p000016', '666666', '未登录'),
(17, 17, 'p000017', '777777', '未登录'),
(18, 18, 'p000018', '888888', '未登录'),
(19, 19, 'p000019', '999999', '未登录'),
(20, 20, 'p000020', '594849', '未登录');

INSERT INTO admin_account (account_id, username, password, name, login_status) VALUES
(1, 'admin', '123456', '系统管理员', '未登录');

INSERT INTO medication_orders (order_id, patient_id, doctor_id, department_id, pharmacy_id, appointment_id, medical_record_id, order_date, order_price, total_price, status, pickup_status) VALUES
(1, 1, 1, 1, 1, NULL, NULL, '2026-01-01 00:00:00', 42, 42, '待取药', '未取药'),
(2, 2, 1, 1, 2, NULL, NULL, '2026-02-02 00:00:00', 32.8, 32.8, '待取药', '未取药'),
(3, 3, 2, 2, 3, NULL, NULL, '2026-03-03 00:00:00', 36, 36, '待取药', '未取药'),
(4, 4, 2, 2, 4, NULL, NULL, '2026-04-04 00:00:00', 31.5, 31.5, '待取药', '未取药'),
(5, 5, 3, 3, 5, NULL, NULL, '2026-05-05 00:00:00', 50.6, 50.6, '待取药', '未取药'),
(6, 6, 3, 3, 6, NULL, NULL, '2026-06-06 00:00:00', 11.5, 11.5, '待取药', '未取药'),
(7, 7, 4, 4, 7, NULL, NULL, '2026-07-07 00:00:00', 37, 37, '待取药', '未取药'),
(8, 8, 4, 4, 8, NULL, NULL, '2026-08-08 00:00:00', 60, 60, '待取药', '未取药'),
(9, 9, 5, 5, 9, NULL, NULL, '2026-09-09 00:00:00', 28.5, 28.5, '待取药', '未取药'),
(10, 10, 5, 5, 10, NULL, NULL, '2026-10-10 00:00:00', 33.6, 33.6, '待取药', '未取药'),
(11, 11, 6, 6, 11, NULL, NULL, '2026-11-11 00:00:00', 12.3, 12.3, '待取药', '未取药'),
(12, 12, 6, 6, 12, NULL, NULL, '2026-12-12 00:00:00', 29.4, 29.4, '待取药', '未取药'),
(13, 13, 7, 7, 13, NULL, NULL, '2026-01-01 00:00:00', 17, 17, '待取药', '未取药'),
(14, 14, 7, 7, 14, NULL, NULL, '2026-02-02 00:00:00', 68.25, 68.25, '待取药', '未取药'),
(15, 15, 8, 8, 15, NULL, NULL, '2026-03-03 00:00:00', 55.6, 55.6, '待取药', '未取药'),
(16, 16, 8, 8, 16, NULL, NULL, '2026-04-04 00:00:00', 76.8, 76.8, '待取药', '未取药'),
(17, 17, 9, 9, 17, NULL, NULL, '2026-05-05 00:00:00', 66, 66, '待取药', '未取药'),
(18, 18, 9, 9, 18, NULL, NULL, '2026-06-06 00:00:00', 60, 60, '待取药', '未取药'),
(19, 19, 10, 10, 19, NULL, NULL, '2026-07-07 00:00:00', 36.5, 36.5, '待取药', '未取药'),
(20, 20, 10, 10, 20, NULL, NULL, '2026-08-08 00:00:00', 84, 84, '待取药', '未取药'),
(21, 1, 1, 1, 1, NULL, NULL, '2026-01-01 00:00:00', 31.5, 31.5, '待取药', '未取药'),
(22, 2, 1, 1, 2, NULL, NULL, '2026-02-02 00:00:00', 24.6, 24.6, '待取药', '未取药'),
(23, 3, 2, 2, 3, NULL, NULL, '2026-03-03 00:00:00', 24, 24, '待取药', '未取药'),
(24, 4, 2, 2, 4, NULL, NULL, '2026-04-04 00:00:00', 15.75, 15.75, '待取药', '未取药'),
(25, 5, 3, 3, 5, NULL, NULL, '2026-05-05 00:00:00', 25.3, 25.3, '待取药', '未取药'),
(26, 6, 3, 3, 6, NULL, NULL, '2026-06-06 00:00:00', 19.6, 19.6, '待取药', '未取药'),
(27, 7, 4, 4, 7, NULL, NULL, '2026-07-07 00:00:00', 31.5, 31.5, '待取药', '未取药'),
(28, 8, 4, 4, 8, NULL, NULL, '2026-08-08 00:00:00', 80, 80, '待取药', '未取药'),
(29, 9, 5, 5, 9, NULL, NULL, '2026-09-09 00:00:00', 42.75, 42.75, '待取药', '未取药'),
(30, 10, 5, 5, 10, NULL, NULL, '2026-10-10 00:00:00', 16.8, 16.8, '待取药', '未取药'),
(31, 11, 6, 6, 11, NULL, NULL, '2026-11-11 00:00:00', 24.6, 24.6, '待取药', '未取药'),
(32, 12, 6, 6, 12, NULL, NULL, '2026-12-12 00:00:00', 34.5, 34.5, '待取药', '未取药'),
(33, 13, 7, 7, 13, NULL, NULL, '2026-01-01 00:00:00', 55.5, 55.5, '待取药', '未取药'),
(34, 14, 7, 7, 14, NULL, NULL, '2026-02-02 00:00:00', 45.5, 45.5, '待取药', '未取药'),
(35, 15, 8, 8, 15, NULL, NULL, '2026-03-03 00:00:00', 41.7, 41.7, '待取药', '未取药'),
(36, 16, 8, 8, 16, NULL, NULL, '2026-04-04 00:00:00', 57.6, 57.6, '待取药', '未取药'),
(37, 17, 9, 9, 17, NULL, NULL, '2026-05-05 00:00:00', 82.5, 82.5, '待取药', '未取药'),
(38, 18, 9, 9, 18, NULL, NULL, '2026-06-06 00:00:00', 60, 60, '待取药', '未取药'),
(39, 19, 10, 10, 19, NULL, NULL, '2026-07-07 00:00:00', 54.75, 54.75, '待取药', '未取药'),
(40, 20, 10, 10, 20, NULL, NULL, '2026-08-08 00:00:00', 74, 74, '待取药', '未取药');

INSERT INTO medical_records (record_id, patient_id, doctor_id, appointment_id, record_date, diagnosis, treatment_plan, prescription_content, admission_id, status, end_at) VALUES
(41, 14, 1, NULL, '2026-11-10 00:00:00', 'Diagnosis 41', NULL, NULL, 41, '已完成', '2026-11-10 00:00:00'),
(42, 15, 2, NULL, '2026-11-11 00:00:00', 'Diagnosis 42', NULL, NULL, 42, '已完成', '2026-11-11 00:00:00'),
(43, 16, 3, NULL, '2026-11-12 00:00:00', 'Diagnosis 43', NULL, NULL, 43, '已完成', '2026-11-12 00:00:00'),
(44, 17, 4, NULL, '2026-11-13 00:00:00', 'Diagnosis 44', NULL, NULL, 44, '已完成', '2026-11-13 00:00:00'),
(45, 18, 5, NULL, '2026-11-14 00:00:00', 'Diagnosis 45', NULL, NULL, 45, '已完成', '2026-11-14 00:00:00'),
(46, 19, 6, NULL, '2026-11-15 00:00:00', 'Diagnosis 46', NULL, NULL, 46, '已完成', '2026-11-15 00:00:00'),
(47, 20, 7, NULL, '2026-11-16 00:00:00', 'Diagnosis 47', NULL, NULL, 47, '已完成', '2026-11-16 00:00:00'),
(48, 1, 8, NULL, '2026-11-17 00:00:00', 'Diagnosis 48', NULL, NULL, 48, '已完成', '2026-11-17 00:00:00'),
(49, 2, 9, NULL, '2026-11-18 00:00:00', 'Diagnosis 49', NULL, NULL, 49, '已完成', '2026-11-18 00:00:00'),
(50, 3, 10, NULL, '2026-11-19 00:00:00', 'Diagnosis 50', NULL, NULL, 50, '已完成', '2026-11-19 00:00:00'),
(51, 4, 11, NULL, '2026-11-20 00:00:00', 'Diagnosis 51', NULL, NULL, 51, '已完成', '2026-11-20 00:00:00'),
(52, 5, 12, NULL, '2026-11-21 00:00:00', 'Diagnosis 52', NULL, NULL, 52, '已完成', '2026-11-21 00:00:00'),
(53, 6, 13, NULL, '2026-11-22 00:00:00', 'Diagnosis 53', NULL, NULL, 53, '已完成', '2026-11-22 00:00:00'),
(54, 7, 14, NULL, '2026-11-23 00:00:00', 'Diagnosis 54', NULL, NULL, 54, '已完成', '2026-11-23 00:00:00'),
(55, 8, 15, NULL, '2026-11-24 00:00:00', 'Diagnosis 55', NULL, NULL, 55, '已完成', '2026-11-24 00:00:00'),
(56, 9, 16, NULL, '2026-11-25 00:00:00', 'Diagnosis 56', NULL, NULL, 56, '已完成', '2026-11-25 00:00:00'),
(57, 10, 17, NULL, '2026-11-26 00:00:00', 'Diagnosis 57', NULL, NULL, 57, '已完成', '2026-11-26 00:00:00'),
(58, 11, 18, NULL, '2026-11-27 00:00:00', 'Diagnosis 58', NULL, NULL, 58, '已完成', '2026-11-27 00:00:00'),
(59, 12, 19, NULL, '2026-11-28 00:00:00', 'Diagnosis 59', NULL, NULL, 59, '已完成', '2026-11-28 00:00:00'),
(60, 13, 20, NULL, '2026-11-29 00:00:00', 'Diagnosis 60', NULL, NULL, 60, '已完成', '2026-11-29 00:00:00'),
(61, 14, 1, NULL, '2026-11-30 00:00:00', 'Diagnosis 61', NULL, NULL, 61, '已完成', '2026-11-30 00:00:00'),
(62, 15, 2, NULL, '2026-12-01 00:00:00', 'Diagnosis 62', NULL, NULL, 62, '已完成', '2026-12-01 00:00:00'),
(63, 16, 3, NULL, '2026-12-02 00:00:00', 'Diagnosis 63', NULL, NULL, 63, '已完成', '2026-12-02 00:00:00'),
(64, 17, 4, NULL, '2026-12-03 00:00:00', 'Diagnosis 64', NULL, NULL, 64, '已完成', '2026-12-03 00:00:00'),
(65, 18, 5, NULL, '2026-12-04 00:00:00', 'Diagnosis 65', NULL, NULL, 65, '已完成', '2026-12-04 00:00:00'),
(66, 19, 6, NULL, '2026-12-05 00:00:00', 'Diagnosis 66', NULL, NULL, 66, '已完成', '2026-12-05 00:00:00'),
(67, 20, 7, NULL, '2026-12-06 00:00:00', 'Diagnosis 67', NULL, NULL, 67, '已完成', '2026-12-06 00:00:00'),
(68, 1, 8, NULL, '2026-12-07 00:00:00', 'Diagnosis 68', NULL, NULL, 68, '已完成', '2026-12-07 00:00:00'),
(69, 2, 9, NULL, '2026-12-08 00:00:00', 'Diagnosis 69', NULL, NULL, 69, '已完成', '2026-12-08 00:00:00'),
(70, 3, 10, NULL, '2026-12-09 00:00:00', 'Diagnosis 70', NULL, NULL, 70, '已完成', '2026-12-09 00:00:00'),
(71, 4, 11, NULL, '2026-12-10 00:00:00', 'Diagnosis 71', NULL, NULL, 71, '已完成', '2026-12-10 00:00:00'),
(72, 5, 12, NULL, '2026-12-11 00:00:00', 'Diagnosis 72', NULL, NULL, 72, '已完成', '2026-12-11 00:00:00'),
(73, 6, 13, NULL, '2026-12-12 00:00:00', 'Diagnosis 73', NULL, NULL, 73, '已完成', '2026-12-12 00:00:00'),
(74, 7, 14, NULL, '2026-12-13 00:00:00', 'Diagnosis 74', NULL, NULL, 74, '已完成', '2026-12-13 00:00:00'),
(75, 8, 15, NULL, '2026-12-14 00:00:00', 'Diagnosis 75', NULL, NULL, 75, '已完成', '2026-12-14 00:00:00'),
(76, 9, 16, NULL, '2026-12-15 00:00:00', 'Diagnosis 76', NULL, NULL, 76, '已完成', '2026-12-15 00:00:00'),
(77, 10, 17, NULL, '2026-12-16 00:00:00', 'Diagnosis 77', NULL, NULL, 77, '已完成', '2026-12-16 00:00:00'),
(78, 11, 18, NULL, '2026-12-17 00:00:00', 'Diagnosis 78', NULL, NULL, 78, '已完成', '2026-12-17 00:00:00'),
(79, 12, 19, NULL, '2026-12-18 00:00:00', 'Diagnosis 79', NULL, NULL, 79, '已完成', '2026-12-18 00:00:00'),
(80, 13, 20, NULL, '2026-12-19 00:00:00', 'Diagnosis 80', NULL, NULL, 80, '已完成', '2026-12-19 00:00:00'),
(1, 4, 3, NULL, '2026-10-01 00:00:00', 'Diagnosis 1', NULL, NULL, 1, '已完成', '2026-10-01 00:00:00'),
(2, 10, 14, NULL, '2026-10-02 00:00:00', 'Diagnosis 2', NULL, NULL, 2, '已完成', '2026-10-02 00:00:00'),
(3, 15, 5, NULL, '2026-10-03 00:00:00', 'Diagnosis 3', NULL, NULL, 3, '已完成', '2026-10-03 00:00:00'),
(4, 9, 8, NULL, '2026-10-04 00:00:00', 'Diagnosis 4', NULL, NULL, 4, '已完成', '2026-10-04 00:00:00'),
(5, 2, 11, NULL, '2026-10-05 00:00:00', 'Diagnosis 5', NULL, NULL, 5, '已完成', '2026-10-05 00:00:00'),
(6, 7, 12, NULL, '2026-10-06 00:00:00', 'Diagnosis 6', NULL, NULL, 6, '已完成', '2026-10-06 00:00:00'),
(7, 13, 17, NULL, '2026-10-07 00:00:00', 'Diagnosis 7', NULL, NULL, 7, '已完成', '2026-10-07 00:00:00'),
(8, 4, 2, NULL, '2026-10-08 00:00:00', 'Diagnosis 8', NULL, NULL, 8, '已完成', '2026-10-08 00:00:00'),
(9, 11, 20, NULL, '2026-10-09 00:00:00', 'Diagnosis 9', NULL, NULL, 9, '已完成', '2026-10-09 00:00:00'),
(10, 18, 1, NULL, '2026-10-10 00:00:00', 'Diagnosis 10', NULL, NULL, 10, '已完成', '2026-10-10 00:00:00'),
(11, 3, 15, NULL, '2026-10-11 00:00:00', 'Diagnosis 11', NULL, NULL, 11, '已完成', '2026-10-11 00:00:00'),
(12, 8, 19, NULL, '2026-10-12 00:00:00', 'Diagnosis 12', NULL, NULL, 12, '已完成', '2026-10-12 00:00:00'),
(13, 1, 16, NULL, '2026-10-13 00:00:00', 'Diagnosis 13', NULL, NULL, 13, '已完成', '2026-10-13 00:00:00'),
(14, 6, 10, NULL, '2026-10-14 00:00:00', 'Diagnosis 14', NULL, NULL, 14, '已完成', '2026-10-14 00:00:00'),
(15, 14, 7, NULL, '2026-10-15 00:00:00', 'Diagnosis 15', NULL, NULL, 15, '已完成', '2026-10-15 00:00:00'),
(16, 16, 2, NULL, '2026-10-16 00:00:00', 'Diagnosis 16', NULL, NULL, 16, '已完成', '2026-10-16 00:00:00'),
(17, 12, 18, NULL, '2026-10-17 00:00:00', 'Diagnosis 17', NULL, NULL, 17, '已完成', '2026-10-17 00:00:00'),
(18, 1, 2, NULL, '2026-10-18 00:00:00', 'Diagnosis 18', NULL, NULL, 18, '已完成', '2026-10-18 00:00:00'),
(19, 19, 9, NULL, '2026-10-19 00:00:00', 'Diagnosis 19', NULL, NULL, 19, '已完成', '2026-10-19 00:00:00'),
(20, 17, 4, NULL, '2026-10-20 00:00:00', 'Diagnosis 20', NULL, NULL, 20, '已完成', '2026-10-20 00:00:00'),
(21, 10, 3, NULL, '2026-10-21 00:00:00', 'Diagnosis 21', NULL, NULL, 21, '已完成', '2026-10-21 00:00:00'),
(22, 5, 14, NULL, '2026-10-22 00:00:00', 'Diagnosis 22', NULL, NULL, 22, '已完成', '2026-10-22 00:00:00'),
(23, 1, 5, NULL, '2026-10-23 00:00:00', 'Diagnosis 23', NULL, NULL, 23, '已完成', '2026-10-23 00:00:00'),
(24, 11, 8, NULL, '2026-10-24 00:00:00', 'Diagnosis 24', NULL, NULL, 24, '已完成', '2026-10-24 00:00:00'),
(25, 8, 11, NULL, '2026-10-25 00:00:00', 'Diagnosis 25', NULL, NULL, 25, '已完成', '2026-10-25 00:00:00'),
(26, 2, 12, NULL, '2026-10-26 00:00:00', 'Diagnosis 26', NULL, NULL, 26, '已完成', '2026-10-26 00:00:00'),
(27, 14, 17, NULL, '2026-10-27 00:00:00', 'Diagnosis 27', NULL, NULL, 27, '已完成', '2026-10-27 00:00:00'),
(28, 17, 2, NULL, '2026-10-28 00:00:00', 'Diagnosis 28', NULL, NULL, 28, '已完成', '2026-10-28 00:00:00'),
(29, 6, 20, NULL, '2026-10-29 00:00:00', 'Diagnosis 29', NULL, NULL, 29, '已完成', '2026-10-29 00:00:00'),
(30, 13, 1, NULL, '2026-10-30 00:00:00', 'Diagnosis 30', NULL, NULL, 30, '已完成', '2026-10-30 00:00:00'),
(31, 1, 15, NULL, '2026-10-31 00:00:00', 'Diagnosis 31', NULL, NULL, 31, '已完成', '2026-10-31 00:00:00'),
(32, 8, 19, NULL, '2026-11-01 00:00:00', 'Diagnosis 32', NULL, NULL, 32, '已完成', '2026-11-01 00:00:00'),
(33, 16, 16, NULL, '2026-11-02 00:00:00', 'Diagnosis 33', NULL, NULL, 33, '已完成', '2026-11-02 00:00:00'),
(34, 12, 10, NULL, '2026-11-03 00:00:00', 'Diagnosis 34', NULL, NULL, 34, '已完成', '2026-11-03 00:00:00'),
(35, 1, 7, NULL, '2026-11-04 00:00:00', 'Diagnosis 35', NULL, NULL, 35, '已完成', '2026-11-04 00:00:00'),
(36, 19, 3, NULL, '2026-11-05 00:00:00', 'Diagnosis 36', NULL, NULL, 36, '已完成', '2026-11-05 00:00:00'),
(37, 10, 18, NULL, '2026-11-06 00:00:00', 'Diagnosis 37', NULL, NULL, 37, '已完成', '2026-11-06 00:00:00'),
(38, 5, 2, NULL, '2026-11-07 00:00:00', 'Diagnosis 38', NULL, NULL, 38, '已完成', '2026-11-07 00:00:00'),
(39, 2, 9, NULL, '2026-11-08 00:00:00', 'Diagnosis 39', NULL, NULL, 39, '已完成', '2026-11-08 00:00:00'),
(40, 13, 4, NULL, '2026-11-09 00:00:00', 'Diagnosis 40', NULL, NULL, 40, '已完成', '2026-11-09 00:00:00');

INSERT INTO order_detail (detail_id, order_id, medication_id, quantity, subtotal) VALUES
(1, 20, 10, 5, 84),
(2, 33, 7, 3, 55.5),
(3, 26, 6, 2, 19.6),
(4, 14, 14, 3, 68.25),
(5, 6, 12, 1, 11.5),
(6, 16, 16, 4, 76.8),
(7, 37, 17, 5, 82.5),
(8, 27, 4, 2, 31.5),
(9, 35, 15, 3, 41.7),
(10, 7, 7, 2, 37),
(11, 18, 18, 4, 60),
(12, 39, 19, 3, 54.75),
(13, 12, 6, 3, 29.4),
(14, 24, 4, 1, 15.75),
(15, 10, 10, 2, 33.6),
(16, 38, 18, 4, 60),
(17, 36, 16, 3, 57.6),
(18, 34, 14, 2, 45.5),
(19, 1, 1, 4, 42),
(20, 30, 10, 1, 16.8),
(21, 40, 20, 5, 74),
(22, 19, 19, 2, 36.5),
(23, 21, 1, 3, 31.5),
(24, 28, 8, 4, 80),
(25, 11, 11, 1, 12.3),
(26, 29, 9, 3, 42.75),
(27, 4, 4, 2, 31.5),
(28, 32, 12, 3, 34.5),
(29, 2, 2, 4, 32.8),
(30, 5, 5, 2, 50.6),
(31, 3, 3, 3, 36),
(32, 17, 17, 4, 66),
(33, 25, 5, 1, 25.3),
(34, 31, 11, 2, 24.6),
(35, 8, 8, 3, 60),
(36, 13, 13, 1, 17),
(37, 15, 15, 4, 55.6),
(38, 9, 9, 2, 28.5),
(39, 22, 2, 3, 24.6),
(40, 23, 3, 2, 24);

ALTER TABLE department AUTO_INCREMENT = 101;
ALTER TABLE wards AUTO_INCREMENT = 101;
ALTER TABLE patients AUTO_INCREMENT = 101;
ALTER TABLE medications AUTO_INCREMENT = 101;
ALTER TABLE pharmacies AUTO_INCREMENT = 101;
ALTER TABLE doctors AUTO_INCREMENT = 101;
ALTER TABLE nurses AUTO_INCREMENT = 101;
ALTER TABLE admin_account AUTO_INCREMENT = 101;
ALTER TABLE n_account AUTO_INCREMENT = 101;
ALTER TABLE doctor_nurse_relations AUTO_INCREMENT = 101;
ALTER TABLE admission_records AUTO_INCREMENT = 101;
ALTER TABLE appointments AUTO_INCREMENT = 101;
ALTER TABLE check_in_records AUTO_INCREMENT = 101;
ALTER TABLE admission_nurse_relations AUTO_INCREMENT = 101;
ALTER TABLE nursing_records AUTO_INCREMENT = 101;
ALTER TABLE medication_orders AUTO_INCREMENT = 101;
ALTER TABLE medical_records AUTO_INCREMENT = 101;
ALTER TABLE order_detail AUTO_INCREMENT = 101;

-- ============================================
-- final dataset overlay
-- ============================================

USE emr;
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- v1.6 builds a larger coherent teaching dataset from a clean slate.
-- Scale: 1000 patients, 100 doctors, 60 nurses, 4000 appointments, 2500 records/orders.
DELETE FROM order_detail;
DELETE FROM nursing_records;
DELETE FROM admission_nurse_relations;
DELETE FROM medical_records;
DELETE FROM medication_orders;
DELETE FROM check_in_records;
DELETE FROM appointments_cancelled;
DELETE FROM appointments;
DELETE FROM admission_records;
DELETE FROM doctor_nurse_relations;
DELETE FROM d_account;
DELETE FROM n_account;
DELETE FROM p_account;
DELETE FROM doctors;
DELETE FROM nurses;
DELETE FROM patients;
DELETE FROM wards;
DELETE FROM medications;
DELETE FROM pharmacies;
DELETE FROM department;

SET FOREIGN_KEY_CHECKS = 1;

INSERT INTO department (department_id, name, location, contact) VALUES
(1, '内科', '门诊楼1层101诊室', '010-10000001'),
(2, '外科', '门诊楼2层201诊室', '010-10000002'),
(3, '儿科', '门诊楼3层301诊室', '010-10000003'),
(4, '眼科', '门诊楼4层401诊室', '010-10000004'),
(5, '口腔科', '门诊楼5层501诊室', '010-10000005'),
(6, '皮肤科', '门诊楼6层601诊室', '010-10000006'),
(7, '耳鼻喉科', '门诊楼7层701诊室', '010-10000007'),
(8, '妇产科', '门诊楼8层801诊室', '010-10000008'),
(9, '神经内科', '门诊楼9层901诊室', '010-10000009'),
(10, '心血管科', '门诊楼10层1001诊室', '010-10000010'),
(11, '肿瘤科', '住院楼1层肿瘤诊区', '010-10000011'),
(12, '消化科', '门诊楼12层1201诊室', '010-10000012'),
(13, '内分泌科', '门诊楼13层1301诊室', '010-10000013'),
(14, '中医科', '门诊楼14层1401诊室', '010-10000014'),
(15, '急诊科', '急诊楼1层抢救诊区', '010-10000015'),
(16, '康复科', '康复楼2层201诊室', '010-10000016'),
(17, '放射科', '医技楼1层放射区', '010-10000017'),
(18, '检验科', '医技楼2层检验区', '010-10000018'),
(19, '药剂科', '门诊楼1层药房区', '010-10000019'),
(20, '床位服务部', '住院楼1层床位管理处', '010-10000020');

INSERT INTO wards (ward_id, type, location, total_capacity, available_beds, cost)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 40
)
SELECT
    n,
    CONCAT(d.name, CASE WHEN MOD(n, 2) = 1 THEN '普通病房' ELSE '观察病房' END),
    CONCAT('住院楼', CHAR(64 + CEIL(n / 8)), '区', 1 + MOD(n - 1, 8), '层'),
    30,
    30,
    120.00 + (d.department_id * 5) + IF(MOD(n, 2) = 0, 30.00, 0.00)
FROM seq
JOIN department d ON d.department_id = CEIL(n / 2);

INSERT INTO medications (medication_id, name, price, stock, specification)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 80
)
SELECT
    n,
    CONCAT('常用药', LPAD(n, 3, '0')),
    ROUND(6.00 + MOD(n * 7, 45) + (MOD(n, 4) * 0.50), 2),
    800 + MOD(n * 17, 500),
    CONCAT('标准规格', LPAD(n, 2, '0'))
FROM seq;

INSERT INTO pharmacies (pharmacy_id, name, location, contact)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 10
)
SELECT
    n,
    CONCAT('药房', LPAD(n, 2, '0')),
    CASE WHEN n <= 6 THEN CONCAT('门诊楼1层', CHAR(64 + n), '区') ELSE CONCAT('住院楼', n - 6, '层') END,
    CONCAT('010-2000', LPAD(n, 4, '0'))
FROM seq;

INSERT INTO patients (patient_id, name, age, gender, contact, id_card)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 1000
)
SELECT
    n,
    CONCAT('患者', LPAD(n, 3, '0')),
    18 + MOD(n * 7, 62),
    IF(MOD(n, 2) = 0, '女', '男'),
    CONCAT('139', LPAD(n, 8, '0')),
    CONCAT('310101', DATE_FORMAT(DATE_ADD('1960-01-01', INTERVAL n MONTH), '%Y%m%d'), LPAD(n, 4, '0'))
FROM seq;

INSERT INTO p_account (account_id, patient_id, username, password, login_status)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 1000
)
SELECT n, n, CONCAT('p', LPAD(n, 6, '0')), '123456', '未登录'
FROM seq;

INSERT INTO doctors (doctor_id, department_id, name, age, gender, contact, id_card)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 100
)
SELECT
    n,
    FLOOR((n - 1) / 5) + 1,
    CONCAT(d.name, CASE MOD(n - 1, 5)
        WHEN 0 THEN '一' WHEN 1 THEN '二' WHEN 2 THEN '三' WHEN 3 THEN '四' ELSE '五' END),
    30 + MOD(n * 3, 28),
    IF(MOD(n, 2) = 0, '女', '男'),
    CONCAT('137', LPAD(n, 8, '0')),
    CONCAT('110101', DATE_FORMAT(DATE_ADD('1970-01-01', INTERVAL n MONTH), '%Y%m%d'), LPAD(n, 4, '0'))
FROM seq
JOIN department d ON d.department_id = FLOOR((n - 1) / 5) + 1;

INSERT INTO d_account (account_id, doctor_id, username, password, login_status)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 100
)
SELECT n, n, CONCAT('dc', LPAD(n, 6, '0')), '123456', '未登录'
FROM seq;

INSERT INTO nurses (nurse_id, department_id, name, age, gender, contact, id_card)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 60
)
SELECT
    n,
    FLOOR((n - 1) / 3) + 1,
    CONCAT(d.name, '护', CASE MOD(n - 1, 3) WHEN 0 THEN '一' WHEN 1 THEN '二' ELSE '三' END),
    24 + MOD(n * 5, 28),
    IF(MOD(n, 3) = 0, '男', '女'),
    CONCAT('188', LPAD(n, 8, '0')),
    CONCAT('510101', DATE_FORMAT(DATE_ADD('1980-01-01', INTERVAL n MONTH), '%Y%m%d'), LPAD(n, 4, '0'))
FROM seq
JOIN department d ON d.department_id = FLOOR((n - 1) / 3) + 1;

INSERT INTO n_account (account_id, nurse_id, username, password, login_status)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 60
)
SELECT n, n, CONCAT('nur', LPAD(n, 6, '0')), '123456', '未登录'
FROM seq;

INSERT INTO doctor_nurse_relations (relation_id, doctor_id, nurse_id)
SELECT
    d.doctor_id,
    d.doctor_id,
    (d.department_id - 1) * 3 + MOD(d.doctor_id - 1, 3) + 1
FROM doctors d;

INSERT INTO appointments (appointment_id, patient_id, doctor_id, department_id, appointment_date, status)
WITH RECURSIVE patients_seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM patients_seq WHERE n < 1000
),
rounds(round_no, base_day) AS (
    SELECT 1, DATE('2026-05-01')
    UNION ALL SELECT 2, DATE('2026-05-08')
    UNION ALL SELECT 3, DATE('2026-05-16')
    UNION ALL SELECT 4, DATE('2026-05-20')
),
base AS (
    SELECT
        (r.round_no - 1) * 1000 + p.n AS appointment_id,
        p.n AS patient_id,
        MOD(p.n + ((r.round_no - 1) * 25) - 1, 100) + 1 AS doctor_id,
        r.round_no,
        r.base_day,
        CASE
            WHEN r.round_no = 1 THEN IF(MOD(p.n, 5) = 0, '已出院', '已完成')
            WHEN r.round_no = 2 THEN IF(MOD(p.n, 4) = 0, '已出院', '已完成')
            WHEN r.round_no = 3 THEN
                CASE MOD(p.n, 5)
                    WHEN 1 THEN '待就诊'
                    WHEN 2 THEN '已签到'
                    WHEN 3 THEN '就诊中'
                    WHEN 4 THEN '住院中'
                    ELSE '已完成'
                END
            ELSE '待就诊'
        END AS status
    FROM patients_seq p
    JOIN rounds r
),
scheduled AS (
    SELECT
        base.*,
        ROW_NUMBER() OVER (PARTITION BY doctor_id, base_day ORDER BY patient_id) AS doctor_day_seq
    FROM base
)
SELECT
    s.appointment_id,
    s.patient_id,
    s.doctor_id,
    d.department_id,
    DATE_ADD(DATE_ADD(s.base_day, INTERVAL 8 HOUR), INTERVAL ((s.doctor_day_seq - 1) * 15) MINUTE),
    s.status
FROM scheduled s
JOIN doctors d ON d.doctor_id = s.doctor_id;

INSERT INTO check_in_records (check_in_id, appointment_id, patient_id, doctor_id, nurse_id, check_in_date, sequence_no, check_in_time, status)
WITH base AS (
    SELECT
        a.*,
        ROW_NUMBER() OVER (PARTITION BY a.doctor_id, DATE(a.appointment_date) ORDER BY a.appointment_date, a.appointment_id) AS sequence_no
    FROM appointments a
    WHERE a.status <> '待就诊'
)
SELECT
    b.appointment_id,
    b.appointment_id,
    b.patient_id,
    b.doctor_id,
    r.nurse_id,
    DATE(b.appointment_date),
    b.sequence_no,
    DATE_SUB(b.appointment_date, INTERVAL 10 MINUTE),
    CASE
        WHEN b.status = '已签到' THEN '已签到'
        WHEN b.status IN ('就诊中', '住院中') THEN '就诊中'
        ELSE '已完成'
    END
FROM base b
JOIN doctor_nurse_relations r ON r.doctor_id = b.doctor_id;

INSERT INTO admission_records (admission_id, patient_id, ward_id, appointment_id, admission_date, discharge_date, admission_reason, status)
SELECT
    a.appointment_id,
    a.patient_id,
    (a.department_id - 1) * 2 + IF(a.status = '住院中', 1, 2),
    a.appointment_id,
    DATE_ADD(a.appointment_date, INTERVAL 30 MINUTE),
    IF(a.status = '已出院', DATE_ADD(a.appointment_date, INTERVAL 3 DAY), NULL),
    CONCAT(d.name, IF(a.status = '已出院', '阶段治疗后出院', '住院观察与连续护理')),
    a.status
FROM appointments a
JOIN department d ON d.department_id = a.department_id
WHERE a.status IN ('住院中', '已出院');

INSERT INTO medical_records (record_id, patient_id, doctor_id, appointment_id, record_date, diagnosis, treatment_plan, prescription_content, admission_id, status, end_at)
SELECT
    a.appointment_id,
    a.patient_id,
    a.doctor_id,
    a.appointment_id,
    DATE_ADD(a.appointment_date, INTERVAL 20 MINUTE),
    CASE a.department_id
        WHEN 1 THEN '上呼吸道感染'
        WHEN 2 THEN '术后切口复查'
        WHEN 3 THEN '儿童急性咽炎'
        WHEN 4 THEN '干眼症'
        WHEN 5 THEN '牙龈炎'
        WHEN 6 THEN '过敏性皮炎'
        WHEN 7 THEN '急性咽喉炎'
        WHEN 8 THEN '妊娠期常规检查'
        WHEN 9 THEN '偏头痛'
        WHEN 10 THEN '高血压随访'
        WHEN 11 THEN '肿瘤术后复查'
        WHEN 12 THEN '急性胃炎'
        WHEN 13 THEN '2型糖尿病随访'
        WHEN 14 THEN '慢性疲劳调理'
        WHEN 15 THEN '急性发热待查'
        WHEN 16 THEN '康复训练复评'
        WHEN 17 THEN '影像检查建议'
        WHEN 18 THEN '检验结果复核'
        WHEN 19 THEN '用药咨询'
        ELSE '床位服务评估'
    END,
    CONCAT('根据', d.name, '评估，完善检查，按医嘱治疗并预约复查。'),
    CASE
        WHEN a.status IN ('住院中', '已出院') THEN '住院用药及护理医嘱'
        WHEN a.status = '就诊中' THEN '门诊处方待确认'
        ELSE '门诊处方已开立'
    END,
    IF(a.status IN ('住院中', '已出院'), a.appointment_id, NULL),
    a.status,
    CASE
        WHEN a.status = '已完成' THEN DATE_ADD(a.appointment_date, INTERVAL 45 MINUTE)
        WHEN a.status = '已出院' THEN DATE_ADD(a.appointment_date, INTERVAL 3 DAY)
        ELSE NULL
    END
FROM appointments a
JOIN department d ON d.department_id = a.department_id
WHERE a.status IN ('已完成', '已出院', '住院中')
   OR (a.status = '就诊中' AND MOD(a.patient_id, 2) = 0);

INSERT INTO admission_nurse_relations (relation_id, admission_id, nurse_id, assigned_at, status)
SELECT
    ROW_NUMBER() OVER (ORDER BY ar.admission_id, n.nurse_id),
    ar.admission_id,
    n.nurse_id,
    ar.admission_date,
    IF(ar.status = '住院中', '在护', '已结束')
FROM admission_records ar
JOIN appointments a ON a.appointment_id = ar.appointment_id
JOIN nurses n ON n.department_id = a.department_id;

INSERT INTO nursing_records (record_id, admission_id, nurse_id, patient_id, care_time, vital_signs, content)
SELECT
    10000 + ar.admission_id * 10 + MOD(n.nurse_id - 1, 3) + 1,
    ar.admission_id,
    n.nurse_id,
    ar.patient_id,
    DATE_ADD(ar.admission_date, INTERVAL ((MOD(n.nurse_id - 1, 3) + 1) * 2) HOUR),
    CONCAT('体温', FORMAT(36.4 + (MOD(ar.admission_id + n.nurse_id, 9) / 10), 1),
           '℃，血压', 110 + MOD(ar.admission_id, 18), '/', 70 + MOD(n.nurse_id, 12), 'mmHg'),
    CONCAT('执行', d.name, '护理计划，记录生命体征和患者主诉。')
FROM admission_records ar
JOIN appointments a ON a.appointment_id = ar.appointment_id
JOIN department d ON d.department_id = a.department_id
JOIN nurses n ON n.department_id = a.department_id;

INSERT INTO medication_orders (order_id, patient_id, doctor_id, department_id, pharmacy_id, appointment_id, medical_record_id, order_date, order_price, total_price, status, pickup_status, pickup_nurse_id, pickup_time)
SELECT
    mr.record_id,
    mr.patient_id,
    mr.doctor_id,
    d.department_id,
    MOD(d.department_id - 1, 10) + 1,
    mr.appointment_id,
    mr.record_id,
    DATE_ADD(mr.record_date, INTERVAL 10 MINUTE),
    0.00,
    0.00,
    CASE
        WHEN mr.status IN ('已完成', '已出院') AND MOD(mr.record_id, 3) <> 0 THEN '已完成'
        ELSE '待取药'
    END,
    CASE
        WHEN mr.status IN ('已完成', '已出院') AND MOD(mr.record_id, 3) <> 0 THEN '已取药'
        ELSE '未取药'
    END,
    CASE
        WHEN mr.status IN ('已完成', '已出院') AND MOD(mr.record_id, 3) <> 0
            THEN r.nurse_id
        ELSE NULL
    END,
    CASE
        WHEN mr.status IN ('已完成', '已出院') AND MOD(mr.record_id, 3) <> 0
            THEN DATE_ADD(mr.record_date, INTERVAL 1 HOUR)
        ELSE NULL
    END
FROM medical_records mr
JOIN doctors d ON d.doctor_id = mr.doctor_id
JOIN doctor_nurse_relations r ON r.doctor_id = mr.doctor_id;

INSERT INTO order_detail (detail_id, order_id, medication_id, quantity, subtotal)
SELECT
    mo.order_id * 10 + slot.slot_no,
    mo.order_id,
    MOD(mo.order_id + slot.slot_no - 1, 80) + 1,
    1 + MOD(mo.order_id + slot.slot_no, 3),
    ROUND(m.price * (1 + MOD(mo.order_id + slot.slot_no, 3)), 2)
FROM medication_orders mo
JOIN (SELECT 1 AS slot_no UNION ALL SELECT 2 UNION ALL SELECT 3) slot
JOIN medications m ON m.medication_id = MOD(mo.order_id + slot.slot_no - 1, 80) + 1;

UPDATE medication_orders mo
JOIN (
    SELECT order_id, SUM(subtotal) AS detail_total
    FROM order_detail
    GROUP BY order_id
) detail_sum ON detail_sum.order_id = mo.order_id
SET mo.order_price = detail_sum.detail_total,
    mo.total_price = detail_sum.detail_total;

INSERT INTO appointments_cancelled (appointment_id, patient_id, doctor_id, department_name, doctor_name, location, appointment_date, status)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 1000
)
SELECT
    9000 + n,
    n,
    MOD(n - 1, 100) + 1,
    dept.name,
    d.name,
    dept.location,
    DATE_ADD(DATE_ADD('2026-05-01 08:00:00', INTERVAL MOD(n - 1, 20) DAY), INTERVAL (FLOOR((n - 1) / 20) * 10) MINUTE),
    '已取消'
FROM seq
JOIN doctors d ON d.doctor_id = MOD(n - 1, 100) + 1
JOIN department dept ON dept.department_id = d.department_id;

UPDATE wards w
LEFT JOIN (
    SELECT ward_id, COUNT(*) AS active_count
    FROM admission_records
    WHERE status = '住院中' AND discharge_date IS NULL
    GROUP BY ward_id
) active ON active.ward_id = w.ward_id
SET w.available_beds = GREATEST(w.total_capacity - COALESCE(active.active_count, 0), 0);

INSERT INTO admin_account (account_id, username, password, name, login_status) VALUES
(1, 'admin', '123456', '系统管理员', '未登录')
ON DUPLICATE KEY UPDATE
username = VALUES(username),
password = VALUES(password),
name = VALUES(name),
login_status = VALUES(login_status);

ALTER TABLE department AUTO_INCREMENT = 21;
ALTER TABLE wards AUTO_INCREMENT = 41;
ALTER TABLE patients AUTO_INCREMENT = 1001;
ALTER TABLE medications AUTO_INCREMENT = 81;
ALTER TABLE pharmacies AUTO_INCREMENT = 11;
ALTER TABLE doctors AUTO_INCREMENT = 101;
ALTER TABLE nurses AUTO_INCREMENT = 61;
ALTER TABLE admin_account AUTO_INCREMENT = 2;
ALTER TABLE p_account AUTO_INCREMENT = 1001;
ALTER TABLE d_account AUTO_INCREMENT = 101;
ALTER TABLE n_account AUTO_INCREMENT = 61;
ALTER TABLE doctor_nurse_relations AUTO_INCREMENT = 101;
ALTER TABLE appointments AUTO_INCREMENT = 4001;
ALTER TABLE check_in_records AUTO_INCREMENT = 4001;
ALTER TABLE admission_records AUTO_INCREMENT = 4001;
ALTER TABLE admission_nurse_relations AUTO_INCREMENT = 3000;
ALTER TABLE nursing_records AUTO_INCREMENT = 50000;
ALTER TABLE medical_records AUTO_INCREMENT = 4001;
ALTER TABLE medication_orders AUTO_INCREMENT = 4001;
ALTER TABLE order_detail AUTO_INCREMENT = 40000;

SELECT 'patients' AS check_item, COUNT(*) AS check_value FROM patients
UNION ALL SELECT 'doctors', COUNT(*) FROM doctors
UNION ALL SELECT 'nurses', COUNT(*) FROM nurses
UNION ALL SELECT 'appointments', COUNT(*) FROM appointments
UNION ALL SELECT 'cancelled_appointments', COUNT(*) FROM appointments_cancelled
UNION ALL SELECT 'check_ins', COUNT(*) FROM check_in_records
UNION ALL SELECT 'admissions', COUNT(*) FROM admission_records
UNION ALL SELECT 'medical_records', COUNT(*) FROM medical_records
UNION ALL SELECT 'medication_orders', COUNT(*) FROM medication_orders
UNION ALL SELECT 'order_details', COUNT(*) FROM order_detail
UNION ALL SELECT 'nursing_records', COUNT(*) FROM nursing_records;

SELECT 'patient_without_appointment' AS check_item, COUNT(*) AS check_value
FROM patients p
LEFT JOIN appointments a ON a.patient_id = p.patient_id
WHERE a.appointment_id IS NULL
UNION ALL
SELECT 'doctor_without_appointment', COUNT(*)
FROM doctors d
LEFT JOIN appointments a ON a.doctor_id = d.doctor_id
WHERE a.appointment_id IS NULL
UNION ALL
SELECT 'nurse_without_check_in', COUNT(*)
FROM nurses n
LEFT JOIN check_in_records c ON c.nurse_id = n.nurse_id
WHERE c.check_in_id IS NULL
UNION ALL
SELECT 'nurse_without_nursing_record', COUNT(*)
FROM nurses n
LEFT JOIN nursing_records nr ON nr.nurse_id = n.nurse_id
WHERE nr.record_id IS NULL
UNION ALL
SELECT 'duplicate_patient_doctor_day', COUNT(*)
FROM (
    SELECT patient_id, doctor_id, DATE(appointment_date), COUNT(*)
    FROM appointments
    WHERE status <> '已取消'
    GROUP BY patient_id, doctor_id, DATE(appointment_date)
    HAVING COUNT(*) > 1
) dup
UNION ALL
SELECT 'bad_appointment_department', COUNT(*)
FROM appointments a
JOIN doctors d ON d.doctor_id = a.doctor_id
WHERE a.department_id <> d.department_id
UNION ALL
SELECT 'bad_record_appointment', COUNT(*)
FROM medical_records mr
JOIN appointments a ON a.appointment_id = mr.appointment_id
WHERE mr.patient_id <> a.patient_id OR mr.doctor_id <> a.doctor_id
UNION ALL
SELECT 'bad_order_total', COUNT(*)
FROM medication_orders mo
JOIN (
    SELECT order_id, SUM(subtotal) AS detail_total
    FROM order_detail
    GROUP BY order_id
) od ON od.order_id = mo.order_id
WHERE mo.total_price <> od.detail_total OR mo.order_price <> od.detail_total
UNION ALL
SELECT 'out_of_20260501_20260520_dates',
    (SELECT COUNT(*) FROM appointments WHERE appointment_date NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59')
    + (SELECT COUNT(*) FROM appointments_cancelled WHERE appointment_date NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59')
    + (SELECT COUNT(*) FROM admission_records WHERE admission_date NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59' OR (discharge_date IS NOT NULL AND discharge_date NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59'))
    + (SELECT COUNT(*) FROM medical_records WHERE record_date NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59' OR (end_at IS NOT NULL AND end_at NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59'))
    + (SELECT COUNT(*) FROM medication_orders WHERE order_date NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59' OR (pickup_time IS NOT NULL AND pickup_time NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59'))
    + (SELECT COUNT(*) FROM check_in_records WHERE check_in_date NOT BETWEEN '2026-05-01' AND '2026-05-20' OR check_in_time NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59')
    + (SELECT COUNT(*) FROM nursing_records WHERE care_time NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59');

SELECT 'appointments_per_patient_min' AS metric, MIN(cnt) AS min_value, MAX(cnt) AS max_value
FROM (SELECT patient_id, COUNT(*) AS cnt FROM appointments GROUP BY patient_id) t
UNION ALL
SELECT 'appointments_per_doctor_min', MIN(cnt), MAX(cnt)
FROM (SELECT doctor_id, COUNT(*) AS cnt FROM appointments GROUP BY doctor_id) t
UNION ALL
SELECT 'checkins_per_nurse_min', MIN(cnt), MAX(cnt)
FROM (SELECT nurse_id, COUNT(*) AS cnt FROM check_in_records GROUP BY nurse_id) t
UNION ALL
SELECT 'nursing_records_per_nurse_min', MIN(cnt), MAX(cnt)
FROM (SELECT nurse_id, COUNT(*) AS cnt FROM nursing_records GROUP BY nurse_id) t;
