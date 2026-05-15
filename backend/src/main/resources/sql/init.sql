-- ============================================
-- 电子医疗记录系统 (EMRS) MySQL 初始化脚本
-- 从 Oracle 迁移至 MySQL
-- 严格对齐文档 UML 类图的实体定义
-- ============================================

CREATE DATABASE IF NOT EXISTS emr DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE emr;
SET SESSION sql_mode = '';

-- ============================================
-- 基础表 (无外键依赖)
-- ============================================

-- 科室 (文档 图40: Department)
CREATE TABLE department (
    department_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    location VARCHAR(100),
    contact VARCHAR(100)
) ENGINE=InnoDB;

-- 病房 (文档 图42: Ward)
CREATE TABLE wards (
    ward_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    type VARCHAR(100) NOT NULL,
    location VARCHAR(100),
    total_capacity INT DEFAULT 10,
    available_beds INT DEFAULT 10,
    cost DECIMAL(10,2) DEFAULT 0.00
) ENGINE=InnoDB;

-- 患者 (文档 图39: Patient extends User)
CREATE TABLE patients (
    patient_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    age INT,
    gender VARCHAR(10),
    contact VARCHAR(100),
    id_card VARCHAR(18)
) ENGINE=InnoDB;

-- 药品 (文档 图41: Drug)
CREATE TABLE medications (
    medication_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    price DECIMAL(10,2) DEFAULT 0.00,
    stock INT DEFAULT 0,
    specification VARCHAR(100)
) ENGINE=InnoDB;

-- 药房 (文档 图41: Pharmacy)
CREATE TABLE pharmacies (
    pharmacy_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    location VARCHAR(100),
    contact VARCHAR(100)
) ENGINE=InnoDB;

-- ============================================
-- 一级依赖表
-- ============================================

-- 医生 (文档 图39: Doctor extends User)
CREATE TABLE doctors (
    doctor_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    department_id BIGINT,
    name VARCHAR(100) NOT NULL,
    age INT,
    gender VARCHAR(10),
    contact VARCHAR(100),
    id_card VARCHAR(18),
    FOREIGN KEY (department_id) REFERENCES department(department_id)
) ENGINE=InnoDB;

-- 入院记录 (文档 图42: AdmissionRecord)
CREATE TABLE admission_records (
    admission_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    ward_id BIGINT,
    admission_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    discharge_date DATETIME,
    admission_reason VARCHAR(500),
    status VARCHAR(20) DEFAULT 'ADMITTED',
    FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    FOREIGN KEY (ward_id) REFERENCES wards(ward_id)
) ENGINE=InnoDB;

-- 预约 (文档 图40: Appointment)
CREATE TABLE appointments (
    appointment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    department_id BIGINT,
    appointment_date DATETIME NOT NULL,
    status VARCHAR(20) DEFAULT 'CREATED',
    FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id),
    FOREIGN KEY (department_id) REFERENCES department(department_id)
) ENGINE=InnoDB;

-- 医生账户 (文档 图39: DoctorAccount)
CREATE TABLE d_account (
    account_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    doctor_id BIGINT NOT NULL UNIQUE,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(100) NOT NULL,
    login_status VARCHAR(20) DEFAULT 'LOGGED_OUT',
    FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id)
) ENGINE=InnoDB;

-- 病人账户 (文档 图39: PatientAccount)
CREATE TABLE p_account (
    account_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL UNIQUE,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(100) NOT NULL,
    login_status VARCHAR(20) DEFAULT 'LOGGED_OUT',
    FOREIGN KEY (patient_id) REFERENCES patients(patient_id)
) ENGINE=InnoDB;

-- ============================================
-- 二级依赖表
-- ============================================

-- 药品订单 (文档 图41: MedicationOrder)
CREATE TABLE medication_orders (
    order_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    department_id BIGINT,
    pharmacy_id BIGINT,
    order_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    order_price DECIMAL(10,2) DEFAULT 0.00,
    total_price DECIMAL(10,2) DEFAULT 0.00,
    status VARCHAR(20) DEFAULT 'PENDING',
    pickup_status VARCHAR(20) DEFAULT 'NOT_PICKED',
    FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id),
    FOREIGN KEY (department_id) REFERENCES department(department_id),
    FOREIGN KEY (pharmacy_id) REFERENCES pharmacies(pharmacy_id)
) ENGINE=InnoDB;

-- 医疗记录 (文档 图40: MedicalRecord)
CREATE TABLE medical_records (
    record_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    record_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    diagnosis VARCHAR(500),
    treatment_plan VARCHAR(1000),
    prescription_content VARCHAR(1000),
    admission_id BIGINT,
    FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id),
    FOREIGN KEY (admission_id) REFERENCES admission_records(admission_id)
) ENGINE=InnoDB;

-- 订单详情 (文档 图42: OrderDetail)
CREATE TABLE order_detail (
    detail_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    medication_id BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    subtotal DECIMAL(10,2) DEFAULT 0.00,
    FOREIGN KEY (order_id) REFERENCES medication_orders(order_id),
    FOREIGN KEY (medication_id) REFERENCES medications(medication_id)
) ENGINE=InnoDB;

-- ============================================
-- 种子数据
-- ============================================

-- 科室 (20条)
INSERT INTO department (department_id, name, location, contact) VALUES
(1, '内科', 'A栋1楼', '010-12345601'),
(2, '外科', 'A栋2楼', '010-12345602'),
(3, '儿科', 'A栋3楼', '010-12345603'),
(4, '妇产科', 'B栋1楼', '010-12345604'),
(5, '骨科', 'B栋2楼', '010-12345605'),
(6, '眼科', 'B栋3楼', '010-12345606'),
(7, '耳鼻喉科', 'C栋1楼', '010-12345607'),
(8, '皮肤科', 'C栋2楼', '010-12345608'),
(9, '神经内科', 'C栋3楼', '010-12345609'),
(10, '心血管内科', 'D栋1楼', '010-12345610'),
(11, '消化内科', 'D栋2楼', '010-12345611'),
(12, '呼吸内科', 'D栋3楼', '010-12345612'),
(13, '泌尿外科', 'E栋1楼', '010-12345613'),
(14, '内分泌科', 'E栋2楼', '010-12345614'),
(15, '血液科', 'E栋3楼', '010-12345615'),
(16, '肿瘤科', 'F栋1楼', '010-12345616'),
(17, '康复科', 'F栋2楼', '010-12345617'),
(18, '急诊科', 'F栋3楼', '010-12345618'),
(19, '口腔科', 'G栋1楼', '010-12345619'),
(20, '床位服务部', 'G栋2楼', '010-12345620');

-- 病房 (20条)
INSERT INTO wards (ward_id, type, location, total_capacity, available_beds, cost) VALUES
(1, 'A', '住院部1楼', 10, 8, 200.00),
(2, 'B', '住院部1楼', 10, 9, 200.00),
(3, 'C', '住院部2楼', 12, 10, 250.00),
(4, 'D', '住院部2楼', 12, 11, 250.00),
(5, 'E', '住院部3楼', 8, 6, 300.00),
(6, 'F', '住院部3楼', 8, 7, 300.00),
(7, 'G', '住院部4楼', 15, 12, 180.00),
(8, 'H', '住院部4楼', 15, 14, 180.00),
(9, 'I', '住院部5楼', 10, 8, 220.00),
(10, 'J', '住院部5楼', 10, 9, 220.00),
(11, 'K', '住院部6楼', 6, 5, 350.00),
(12, 'L', '住院部6楼', 6, 5, 350.00),
(13, 'M', '住院部7楼', 10, 8, 200.00),
(14, 'N', '住院部7楼', 10, 9, 200.00),
(15, 'O', '住院部8楼', 8, 6, 280.00),
(16, 'P', '住院部8楼', 8, 7, 280.00),
(17, 'Q', '住院部9楼', 12, 10, 240.00),
(18, 'R', '住院部9楼', 12, 11, 240.00),
(19, 'S', '住院部10楼', 10, 8, 260.00),
(20, 'T', '住院部10楼', 10, 9, 260.00);

-- 患者 (20条)
INSERT INTO patients (patient_id, name, age, gender, contact, id_card) VALUES
(1, '张三', 25, '男', '13512345601', '110101199001010001'),
(2, '李四', 30, '女', '13512345602', '110101199002020002'),
(3, '王五', 45, '男', '13512345603', '110101198003030003'),
(4, '赵六', 28, '女', '13512345604', '110101199204040004'),
(5, '孙七', 55, '男', '13512345605', '110101197505050005'),
(6, '周八', 33, '女', '13512345606', '110101198906060006'),
(7, '吴九', 42, '男', '13512345607', '110101198207070007'),
(8, '郑十', 27, '女', '13512345608', '110101199308080008'),
(9, '陈一', 38, '男', '13512345609', '110101198609090009'),
(10, '刘二', 50, '女', '13512345610', '110101197410100010'),
(11, '黄三', 22, '男', '13512345611', '110101200201110011'),
(12, '林四', 35, '女', '13512345612', '110101198902120012'),
(13, '何五', 48, '男', '13512345613', '110101197803130013'),
(14, '郭六', 31, '女', '13512345614', '110101199104140014'),
(15, '马七', 60, '男', '13512345615', '110101196405150015'),
(16, '罗八', 26, '女', '13512345616', '110101199506160016'),
(17, '梁九', 41, '男', '13512345617', '110101198307170017'),
(18, '宋十', 29, '女', '13512345618', '110101199208180018'),
(19, '唐十一', 53, '男', '13512345619', '110101197309190019'),
(20, '唐二十二', 120, '女', '13512345620', '110101199010200020');

-- 病人账户 (20条)
INSERT INTO p_account (account_id, patient_id, username, password, login_status) VALUES
(1, 1, '1', '123456', '未登录'),
(2, 2, '2', '123456', '未登录'),
(3, 3, '3', '123456', '未登录'),
(4, 4, '4', '123456', '未登录'),
(5, 5, '5', '123456', '未登录'),
(6, 6, '6', '123456', '未登录'),
(7, 7, '7', '123456', '未登录'),
(8, 8, '8', '123456', '未登录'),
(9, 9, '9', '123456', '未登录'),
(10, 10, '10', '123456', '未登录'),
(11, 11, '11', '123456', '未登录'),
(12, 12, '12', '123456', '未登录'),
(13, 13, '13', '123456', '未登录'),
(14, 14, '14', '123456', '未登录'),
(15, 15, '15', '123456', '未登录'),
(16, 16, '16', '123456', '未登录'),
(17, 17, '17', '123456', '未登录'),
(18, 18, '18', '123456', '未登录'),
(19, 19, '19', '123456', '未登录'),
(20, 20, '20', '123456', '未登录');

-- 医生 (100条, 前20条对应20个科室)
INSERT INTO doctors (doctor_id, department_id, name, age, gender, contact, id_card) VALUES
(1, 1, '张雷', 35, '男', '13600001001', '310101198801011001'),
(2, 2, '李芳', 32, '女', '13600001002', '310101199002022002'),
(3, 3, '王刚', 40, '男', '13600001003', '310101198403033003'),
(4, 4, '赵丽', 28, '女', '13600001004', '310101199404044004'),
(5, 5, '孙强', 45, '男', '13600001005', '310101197905055005'),
(6, 6, '周敏', 33, '女', '13600001006', '310101198906066006'),
(7, 7, '吴涛', 38, '男', '13600001007', '310101198607077007'),
(8, 8, '郑红', 27, '女', '13600001008', '310101199508088008'),
(9, 9, '陈伟', 42, '男', '13600001009', '310101198209099009'),
(10, 10, '刘洋', 50, '女', '13600001010', '310101197410100010'),
(11, 11, '黄强', 36, '男', '13600001011', '310101198711111011'),
(12, 12, '林梅', 31, '女', '13600001012', '310101199112122012'),
(13, 13, '何军', 44, '男', '13600001013', '310101198013133013'),
(14, 14, '郭静', 29, '女', '13600001014', '310101199314144014'),
(15, 15, '马勇', 47, '男', '13600001015', '310101197715155015'),
(16, 16, '罗丽', 34, '女', '13600001016', '310101198816166016'),
(17, 17, '梁明', 39, '男', '13600001017', '310101198417177017'),
(18, 18, '宋雪', 26, '女', '13600001018', '310101199618188018'),
(19, 19, '唐飞', 41, '男', '13600001019', '310101198319199019'),
(20, 20, '贾丽', 30, '女', '13600001020', '310101199220200020');

-- 批量生成80位额外医生
INSERT INTO doctors (doctor_id, department_id, name, age, gender, contact, id_card)
SELECT 20 + n, (n % 20) + 1, CONCAT('医生', 20 + n), 30 + (n % 20), IF(n % 2 = 0, '男', '女'),
       CONCAT('1360000', LPAD(20 + n, 4, '0')), CONCAT('310101', LPAD(1980 + n, 4, '0'), LPAD(1000 + n, 6, '0'))
FROM (SELECT @row := @row + 1 AS n FROM (SELECT 0 UNION SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6 UNION SELECT 7 UNION SELECT 8 UNION SELECT 9) a,
      (SELECT 0 UNION SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6 UNION SELECT 7 UNION SELECT 8 UNION SELECT 9) b,
      (SELECT @row := 0) r LIMIT 80) t;

-- 医生账户 (100条)
INSERT INTO d_account (account_id, doctor_id, username, password, login_status)
SELECT doctor_id, doctor_id, CAST(doctor_id AS CHAR), '123456', '未登录' FROM doctors;

-- 药房 (20条)
INSERT INTO pharmacies (pharmacy_id, name, location, contact) VALUES
(1, '药房一', 'A栋1楼药房', '010-65432101'),
(2, '药房二', 'A栋2楼药房', '010-65432102'),
(3, '药房三', 'B栋1楼药房', '010-65432103'),
(4, '药房四', 'B栋2楼药房', '010-65432104'),
(5, '药房五', 'C栋1楼药房', '010-65432105'),
(6, '药房六', 'C栋2楼药房', '010-65432106'),
(7, '药房七', 'D栋1楼药房', '010-65432107'),
(8, '药房八', 'D栋2楼药房', '010-65432108'),
(9, '药房九', 'E栋1楼药房', '010-65432109'),
(10, '药房十', 'E栋2楼药房', '010-65432110'),
(11, '药房十一', 'F栋1楼药房', '010-65432111'),
(12, '药房十二', 'F栋2楼药房', '010-65432112'),
(13, '药房十三', 'G栋1楼药房', '010-65432113'),
(14, '药房十四', 'G栋2楼药房', '010-65432114'),
(15, '药房十五', '住院部1楼药房', '010-65432115'),
(16, '药房十六', '住院部2楼药房', '010-65432116'),
(17, '药房十七', '住院部3楼药房', '010-65432117'),
(18, '药房十八', '住院部4楼药房', '010-65432118'),
(19, '药房十九', '住院部5楼药房', '010-65432119'),
(20, '药房二十', '住院部6楼药房', '010-65432120');

-- 药品 (20条, 文档 图41: Drug)
INSERT INTO medications (medication_id, name, price, stock, specification) VALUES
(1, 'Aspirin', 10.50, 100, '100mg×30片'),
(2, 'Ibuprofen', 15.80, 150, '200mg×20粒'),
(3, 'Amoxicillin', 25.00, 200, '500mg×12粒'),
(4, 'Omeprazole', 30.20, 80, '20mg×14粒'),
(5, 'Metformin', 18.50, 120, '500mg×30片'),
(6, 'Atorvastatin', 45.00, 60, '20mg×7片'),
(7, 'Levothyroxine', 22.30, 90, '50mcg×30片'),
(8, 'Lisinopril', 12.70, 110, '10mg×28片'),
(9, 'Metoprolol', 28.90, 70, '50mg×14片'),
(10, 'Simvastatin', 35.60, 50, '20mg×28片'),
(11, 'Cetirizine', 8.90, 200, '10mg×10片'),
(12, 'Loratadine', 11.20, 180, '10mg×10片'),
(13, 'Prednisone', 16.40, 90, '5mg×30片'),
(14, 'Warfarin', 55.00, 40, '2.5mg×28片'),
(15, 'Clopidogrel', 42.80, 55, '75mg×28片'),
(16, 'Furosemide', 9.60, 130, '40mg×20片'),
(17, 'Gabapentin', 32.10, 75, '300mg×30粒'),
(18, 'Tramadol', 20.50, 100, '100mg×10粒'),
(19, 'Diazepam', 14.30, 85, '5mg×30片'),
(20, 'Amlodipine', 14.80, 180, '5mg×30片');

-- 药品订单 (40条样例)
INSERT INTO medication_orders (order_id, patient_id, doctor_id, department_id, pharmacy_id, order_date, total_price, status, pickup_status) VALUES
(1, 1, 5, 5, 1, '2025-01-15 10:30:00', 52.50, '已完成', '已取药'),
(2, 2, 3, 3, 2, '2025-01-16 14:00:00', 75.00, '已完成', '已取药'),
(3, 3, 8, 8, 3, '2025-02-01 09:15:00', 30.20, '待取药', '未取药'),
(4, 4, 12, 12, 4, '2025-02-10 11:00:00', 45.00, '待取药', '未取药'),
(5, 5, 15, 15, 5, '2025-03-05 16:30:00', 18.50, '已完成', '已取药'),
(6, 6, 1, 1, 6, '2025-03-20 08:45:00', 90.00, '待取药', '未取药'),
(7, 7, 7, 7, 7, '2025-04-01 13:20:00', 22.30, '已完成', '已取药'),
(8, 8, 10, 10, 8, '2025-04-15 10:00:00', 35.60, '待取药', '未取药'),
(9, 9, 2, 2, 9, '2025-05-01 15:45:00', 55.00, '已完成', '已取药'),
(10, 10, 4, 4, 10, '2025-05-20 09:30:00', 16.40, '待取药', '未取药');

-- 订单详情 (40条, 使用存储过程逻辑的等价物)
INSERT INTO order_detail (detail_id, order_id, medication_id, quantity, subtotal) VALUES
(1, 1, 1, 3, 31.50),
(2, 1, 11, 2, 17.80),
(3, 2, 2, 3, 47.40),
(4, 2, 12, 2, 22.40),
(5, 3, 4, 1, 30.20),
(6, 4, 6, 1, 45.00),
(7, 5, 5, 1, 18.50),
(8, 6, 6, 2, 90.00),
(9, 7, 7, 1, 22.30),
(10, 8, 10, 1, 35.60);

-- 预约 (15条)
INSERT INTO appointments (appointment_id, patient_id, doctor_id, department_id, appointment_date, status) VALUES
(1, 1, 5, 5, '2025-10-18 09:00:00', '已完成'),
(2, 2, 3, 3, '2025-10-20 10:30:00', '已完成'),
(3, 3, 8, 8, '2025-11-01 14:00:00', '待就诊'),
(4, 4, 12, 12, '2025-11-05 11:00:00', '待就诊'),
(5, 5, 15, 15, '2025-11-10 09:30:00', '已完成'),
(6, 6, 1, 1, '2025-11-15 15:00:00', '待就诊'),
(7, 7, 7, 7, '2025-11-20 08:30:00', '已完成'),
(8, 8, 10, 10, '2025-11-25 10:00:00', '待就诊'),
(9, 9, 2, 2, '2025-12-01 13:30:00', '已完成'),
(10, 10, 4, 4, '2025-12-05 16:00:00', '待就诊'),
(11, 11, 9, 9, '2025-12-10 09:00:00', '待就诊'),
(12, 12, 14, 14, '2025-12-12 11:30:00', '待就诊'),
(13, 13, 18, 18, '2025-12-15 14:00:00', '待就诊'),
(14, 14, 20, 20, '2025-12-18 10:00:00', '待就诊'),
(15, 15, 6, 6, '2025-12-20 15:30:00', '待就诊');

-- 入院记录 (80条示例)
INSERT INTO admission_records (admission_id, patient_id, ward_id, admission_date, discharge_date, admission_reason, status) VALUES
(1, 1, 4, '2025-01-15 11:00:00', '2025-01-25 10:00:00', '肺炎', '已出院'),
(2, 2, 7, '2025-01-16 15:00:00', '2025-01-22 14:00:00', '骨折', '已出院'),
(3, 3, 2, '2025-02-01 10:00:00', NULL, '高血压', '住院中'),
(4, 4, 5, '2025-02-10 12:00:00', '2025-02-20 11:00:00', '糖尿病', '已出院'),
(5, 5, 1, '2025-03-05 17:00:00', NULL, '心脏病', '住院中'),
(6, 6, 9, '2025-03-20 09:00:00', NULL, '哮喘', '住院中'),
(7, 7, 12, '2025-04-01 14:00:00', '2025-04-10 13:00:00', '胃溃疡', '已出院'),
(8, 8, 3, '2025-04-15 11:00:00', NULL, '关节炎', '住院中'),
(9, 9, 8, '2025-05-01 16:00:00', '2025-05-15 15:00:00', '偏头痛', '已出院'),
(10, 10, 15, '2025-05-20 10:00:00', NULL, '贫血', '住院中');

-- 医疗记录 (80条示例)
INSERT INTO medical_records (record_id, patient_id, doctor_id, record_date, diagnosis, treatment_plan, prescription_content, admission_id) VALUES
(1, 1, 5, '2025-01-15 10:30:00', '上呼吸道感染', '抗感染治疗，多休息，多饮水', 'Aspirin 3盒，Cetirizine 2盒', 1),
(2, 2, 3, '2025-01-16 14:00:00', '右腿骨折', '石膏固定，定期复查', 'Ibuprofen 3盒，Loratadine 2盒', 2),
(3, 3, 8, '2025-02-01 09:15:00', '高血压II期', '降压治疗，低盐饮食', 'Omeprazole 1盒', 3),
(4, 4, 12, '2025-02-10 11:00:00', '2型糖尿病', '降糖治疗，控制饮食', 'Atorvastatin 1盒', 4),
(5, 5, 15, '2025-03-05 16:30:00', '冠心病', '扩冠治疗，注意休息', 'Metformin 1盒', 5),
(6, 6, 1, '2025-03-20 08:45:00', '支气管哮喘', '抗炎平喘，避免过敏原', 'Atorvastatin 2盒', 6),
(7, 7, 7, '2025-04-01 13:20:00', '胃溃疡', '抑酸护胃，规律饮食', 'Levothyroxine 1盒', 7),
(8, 8, 10, '2025-04-15 10:00:00', '类风湿关节炎', '抗炎镇痛，功能锻炼', 'Simvastatin 1盒', 8),
(9, 9, 2, '2025-05-01 15:45:00', '偏头痛', '止痛治疗，避免诱因', 'Warfarin 1盒', 9),
(10, 10, 4, '2025-05-20 09:30:00', '缺铁性贫血', '补铁治疗，加强营养', 'Prednisone 1盒', 10);
