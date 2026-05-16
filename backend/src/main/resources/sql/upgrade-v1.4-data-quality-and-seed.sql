USE emr;
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 基础字典补齐，保证后续业务测试数据外键稳定。
INSERT INTO department (department_id, name, location, contact) VALUES
(1, '内科', '1号楼101室', '010-12345678'),
(2, '外科', '2号楼201室', '021-98765432'),
(3, '儿科', '3号楼301室', '020-23456789')
ON DUPLICATE KEY UPDATE
name = VALUES(name), location = VALUES(location), contact = VALUES(contact);

INSERT INTO wards (ward_id, type, location, total_capacity, available_beds, cost) VALUES
(1, 'A', '住院楼A区1层', 10, 8, 1000.00),
(2, 'B', '住院楼A区2层', 8, 6, 800.00),
(3, 'C', '住院楼B区1层', 12, 10, 1200.00)
ON DUPLICATE KEY UPDATE
type = VALUES(type), location = VALUES(location),
total_capacity = GREATEST(total_capacity, VALUES(total_capacity)),
available_beds = LEAST(GREATEST(available_beds, 0), GREATEST(total_capacity, VALUES(total_capacity))),
cost = VALUES(cost);

INSERT INTO medications (medication_id, name, price, stock, specification) VALUES
(1, '阿司匹林', 10.50, 160, '100mg*30片'),
(2, '对乙酰氨基酚', 8.20, 180, '0.5g*20片'),
(3, '布洛芬', 12.00, 150, '0.2g*24片'),
(5, '阿莫西林', 25.30, 130, '0.25g*24粒')
ON DUPLICATE KEY UPDATE
name = VALUES(name), price = VALUES(price),
stock = GREATEST(stock, VALUES(stock)), specification = VALUES(specification);

INSERT INTO pharmacies (pharmacy_id, name, location, contact) VALUES
(1, '门诊药房', '门诊大楼A区一楼', '010-12345678'),
(2, '住院药房', '住院楼一楼', '010-12345679')
ON DUPLICATE KEY UPDATE
name = VALUES(name), location = VALUES(location), contact = VALUES(contact);

-- 修复早期脚本在非 UTF-8 控制台下写入的护士姓名乱码，并增加同科室多护士样例。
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
(20, 20, '谢安', 33, '男', '18800010020', '510101199301010020'),
(21, 1, '何清', 30, '女', '18800010021', '510101199601010021'),
(22, 1, '马宁', 27, '男', '18800010022', '510101199901010022'),
(23, 2, '唐佳', 32, '女', '18800010023', '510101199401010023'),
(24, 2, '邓晨', 29, '男', '18800010024', '510101199701010024')
ON DUPLICATE KEY UPDATE
department_id = VALUES(department_id), name = VALUES(name), age = VALUES(age),
gender = VALUES(gender), contact = VALUES(contact), id_card = VALUES(id_card);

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
(20, 20, 'nur000020', '123456', '未登录'),
(21, 21, 'nur000021', '123456', '未登录'),
(22, 22, 'nur000022', '123456', '未登录'),
(23, 23, 'nur000023', '123456', '未登录'),
(24, 24, 'nur000024', '123456', '未登录')
ON DUPLICATE KEY UPDATE
nurse_id = VALUES(nurse_id), username = VALUES(username),
password = VALUES(password), login_status = VALUES(login_status);

INSERT IGNORE INTO doctor_nurse_relations (doctor_id, nurse_id)
SELECT d.doctor_id, n.nurse_id
FROM doctors d
JOIN nurses n ON n.department_id = d.department_id;

-- 固定演示业务数据保持幂等：仅清理 10001-10007 这组种子预约/住院链路。
-- 这样自动化测试后重复执行脚本，会恢复为标准演示状态，不会误删用户新增业务。
DELETE od FROM order_detail od
JOIN medication_orders mo ON mo.order_id = od.order_id
WHERE mo.order_id IN (10001, 10002, 10003)
   OR mo.appointment_id BETWEEN 10001 AND 10007
   OR mo.medical_record_id IN (
        SELECT record_id FROM medical_records
        WHERE appointment_id BETWEEN 10001 AND 10007
           OR admission_id IN (10001, 10002, 10003)
   );
DELETE FROM order_detail WHERE order_id IN (10001, 10002, 10003);
DELETE FROM medication_orders
WHERE order_id IN (10001, 10002, 10003)
   OR appointment_id BETWEEN 10001 AND 10007
   OR medical_record_id IN (
        SELECT record_id FROM medical_records
        WHERE appointment_id BETWEEN 10001 AND 10007
           OR admission_id IN (10001, 10002, 10003)
   );
DELETE FROM nursing_records WHERE admission_id IN (10001, 10002, 10003);
DELETE FROM admission_nurse_relations WHERE admission_id IN (10001, 10002, 10003);
DELETE FROM check_in_records WHERE appointment_id BETWEEN 10001 AND 10007;
DELETE FROM medical_records
WHERE record_id IN (10001, 10002, 10003, 10004, 10005)
   OR appointment_id BETWEEN 10001 AND 10007
   OR admission_id IN (10001, 10002, 10003);
DELETE FROM admission_records WHERE admission_id IN (10001, 10002, 10003);
DELETE FROM appointments WHERE appointment_id BETWEEN 10001 AND 10007;

-- 业务数据补齐：当天门诊队列、医生完成就诊验证、住院护理、护士取药。
INSERT INTO appointments (appointment_id, patient_id, doctor_id, department_id, appointment_date, status) VALUES
(10001, 1, 1, 1, '2026-05-16 09:00:00', '待就诊'),
(10002, 2, 1, 1, '2026-05-16 09:30:00', '已签到'),
(10003, 3, 1, 1, '2026-05-16 10:00:00', '就诊中'),
(10004, 4, 1, 1, '2026-05-16 10:30:00', '就诊中'),
(10005, 5, 1, 1, '2026-05-16 11:00:00', '住院中'),
(10006, 6, 2, 2, '2026-05-16 09:20:00', '住院中'),
(10007, 7, 2, 2, '2026-05-16 14:00:00', '已完成')
ON DUPLICATE KEY UPDATE
patient_id = VALUES(patient_id), doctor_id = VALUES(doctor_id),
department_id = VALUES(department_id), appointment_date = VALUES(appointment_date),
status = VALUES(status);

INSERT INTO check_in_records (check_in_id, appointment_id, patient_id, doctor_id, nurse_id, check_in_date, sequence_no, check_in_time, status) VALUES
(10002, 10002, 2, 1, 1, '2026-05-16', 1, '2026-05-16 09:20:00', '已签到'),
(10003, 10003, 3, 1, 1, '2026-05-16', 2, '2026-05-16 09:50:00', '就诊中'),
(10004, 10004, 4, 1, 21, '2026-05-16', 3, '2026-05-16 10:20:00', '就诊中'),
(10005, 10005, 5, 1, 21, '2026-05-16', 4, '2026-05-16 10:45:00', '就诊中'),
(10006, 10006, 6, 2, 2, '2026-05-16', 1, '2026-05-16 09:05:00', '就诊中')
ON DUPLICATE KEY UPDATE
appointment_id = VALUES(appointment_id), patient_id = VALUES(patient_id),
doctor_id = VALUES(doctor_id), nurse_id = VALUES(nurse_id),
check_in_date = VALUES(check_in_date), sequence_no = VALUES(sequence_no),
check_in_time = VALUES(check_in_time), status = VALUES(status);

INSERT INTO admission_records (admission_id, patient_id, ward_id, appointment_id, admission_date, discharge_date, admission_reason, status) VALUES
(10001, 5, 1, 10005, '2026-05-16 11:20:00', NULL, '肺部感染住院观察', '住院中'),
(10002, 6, 2, 10006, '2026-05-16 09:45:00', NULL, '术后护理与换药', '住院中'),
(10003, 8, 3, NULL, '2026-05-15 15:10:00', NULL, '高热待查住院观察', '住院中')
ON DUPLICATE KEY UPDATE
patient_id = VALUES(patient_id), ward_id = VALUES(ward_id),
appointment_id = VALUES(appointment_id), admission_date = VALUES(admission_date),
discharge_date = VALUES(discharge_date), admission_reason = VALUES(admission_reason),
status = VALUES(status);

INSERT INTO medical_records (record_id, patient_id, doctor_id, appointment_id, record_date, diagnosis, treatment_plan, prescription_content, admission_id, status, end_at) VALUES
(10001, 4, 1, 10004, '2026-05-16 10:35:00', '急性胃炎', '清淡饮食，规律服药，三日后复诊', '抑酸护胃药物治疗', NULL, '就诊中', NULL),
(10002, 5, 1, 10005, '2026-05-16 11:15:00', '肺部感染', '住院抗感染治疗并每日复查体温', '抗感染及雾化治疗', 10001, '住院中', NULL),
(10003, 6, 2, 10006, '2026-05-16 09:40:00', '术后切口护理', '住院换药并观察切口恢复', '抗感染及换药治疗', 10002, '住院中', NULL),
(10004, 7, 2, 10007, '2026-05-16 14:30:00', '扭伤复诊', '局部制动，外用药物，必要时复查', '外用止痛药', NULL, '已完成', '2026-05-16 14:50:00'),
(10005, 8, 1, NULL, '2026-05-15 15:20:00', '高热待查', '住院观察体温变化，完善血常规检查', '退热及补液治疗', 10003, '住院中', NULL)
ON DUPLICATE KEY UPDATE
patient_id = VALUES(patient_id), doctor_id = VALUES(doctor_id),
appointment_id = VALUES(appointment_id), record_date = VALUES(record_date),
diagnosis = VALUES(diagnosis), treatment_plan = VALUES(treatment_plan),
prescription_content = VALUES(prescription_content), admission_id = VALUES(admission_id),
status = VALUES(status), end_at = VALUES(end_at);

INSERT INTO admission_nurse_relations (relation_id, admission_id, nurse_id, assigned_at, status) VALUES
(10001, 10001, 1, '2026-05-16 11:20:00', '在护'),
(10002, 10001, 21, '2026-05-16 11:20:00', '在护'),
(10003, 10002, 2, '2026-05-16 09:45:00', '在护'),
(10004, 10002, 23, '2026-05-16 09:45:00', '在护'),
(10005, 10003, 1, '2026-05-15 15:10:00', '在护')
ON DUPLICATE KEY UPDATE
admission_id = VALUES(admission_id), nurse_id = VALUES(nurse_id),
assigned_at = VALUES(assigned_at), status = VALUES(status);

INSERT INTO nursing_records (record_id, admission_id, nurse_id, patient_id, care_time, vital_signs, content) VALUES
(10001, 10001, 1, 5, '2026-05-16 12:00:00', '体温37.8℃，血压122/78mmHg', '完成入院宣教，指导患者按时雾化并观察咳嗽情况。'),
(10002, 10001, 21, 5, '2026-05-16 15:30:00', '体温37.4℃，血氧98%', '复测体温较前下降，患者无明显胸闷，继续观察。'),
(10003, 10002, 2, 6, '2026-05-16 10:30:00', '体温36.8℃，血压118/76mmHg', '完成切口换药，敷料干燥，无明显渗出。'),
(10004, 10003, 1, 8, '2026-05-15 18:20:00', '体温38.6℃，脉搏96次/分', '遵医嘱物理降温并记录饮水量。')
ON DUPLICATE KEY UPDATE
admission_id = VALUES(admission_id), nurse_id = VALUES(nurse_id),
patient_id = VALUES(patient_id), care_time = VALUES(care_time),
vital_signs = VALUES(vital_signs), content = VALUES(content);

INSERT INTO medication_orders (order_id, patient_id, doctor_id, department_id, pharmacy_id, appointment_id, medical_record_id, order_date, order_price, total_price, status, pickup_status, pickup_nurse_id, pickup_time) VALUES
(10001, 4, 1, 1, 1, 10004, 10001, '2026-05-16 10:40:00', 35.20, 35.20, '待取药', '未取药', NULL, NULL),
(10002, 5, 1, 1, 2, 10005, 10002, '2026-05-16 11:35:00', 50.60, 50.60, '已完成', '已取药', 1, '2026-05-16 12:10:00'),
(10003, 6, 2, 2, 2, 10006, 10003, '2026-05-16 10:05:00', 25.30, 25.30, '待取药', '未取药', NULL, NULL)
ON DUPLICATE KEY UPDATE
patient_id = VALUES(patient_id), doctor_id = VALUES(doctor_id),
department_id = VALUES(department_id), pharmacy_id = VALUES(pharmacy_id),
appointment_id = VALUES(appointment_id), medical_record_id = VALUES(medical_record_id),
order_date = VALUES(order_date), order_price = VALUES(order_price),
total_price = VALUES(total_price), status = VALUES(status),
pickup_status = VALUES(pickup_status), pickup_nurse_id = VALUES(pickup_nurse_id),
pickup_time = VALUES(pickup_time);

INSERT INTO order_detail (detail_id, order_id, medication_id, quantity, subtotal) VALUES
(10001, 10001, 1, 2, 21.00),
(10002, 10001, 2, 1, 8.20),
(10003, 10002, 5, 2, 50.60),
(10004, 10003, 5, 1, 25.30)
ON DUPLICATE KEY UPDATE
order_id = VALUES(order_id), medication_id = VALUES(medication_id),
quantity = VALUES(quantity), subtotal = VALUES(subtotal);

-- 旧数据治理：空值补齐、历史 2025 日期统一调整到 2026。
UPDATE department SET location = CONCAT('院区', department_id, '号诊室') WHERE location IS NULL OR location = '';
UPDATE department SET contact = CONCAT('010-1000', LPAD(department_id, 4, '0')) WHERE contact IS NULL OR contact = '';

UPDATE wards SET location = CONCAT('住院楼', ward_id, '区') WHERE location IS NULL OR location = '';
UPDATE wards SET total_capacity = 10 WHERE total_capacity IS NULL OR total_capacity <= 0;
UPDATE wards SET available_beds = total_capacity WHERE available_beds IS NULL OR available_beds < 0;
UPDATE wards SET cost = 0.00 WHERE cost IS NULL;

UPDATE patients SET age = 30 WHERE age IS NULL;
UPDATE patients SET gender = '未填' WHERE gender IS NULL OR gender = '';
UPDATE patients SET contact = CONCAT('139', LPAD(patient_id, 8, '0')) WHERE contact IS NULL OR contact = '';
UPDATE patients SET id_card = CONCAT('310101199001', LPAD(patient_id, 6, '0')) WHERE id_card IS NULL OR id_card = '';

UPDATE doctors SET department_id = 1 WHERE department_id IS NULL;
UPDATE doctors SET age = 35 WHERE age IS NULL;
UPDATE doctors SET gender = '未填' WHERE gender IS NULL OR gender = '';
UPDATE doctors SET contact = CONCAT('138', LPAD(doctor_id, 8, '0')) WHERE contact IS NULL OR contact = '';
UPDATE doctors SET id_card = CONCAT('110101198001', LPAD(doctor_id, 6, '0')) WHERE id_card IS NULL OR id_card = '';

UPDATE nurses SET age = 30 WHERE age IS NULL;
UPDATE nurses SET gender = '未填' WHERE gender IS NULL OR gender = '';
UPDATE nurses SET contact = CONCAT('188', LPAD(nurse_id, 8, '0')) WHERE contact IS NULL OR contact = '';
UPDATE nurses SET id_card = CONCAT('510101199701', LPAD(nurse_id, 6, '0')) WHERE id_card IS NULL OR id_card = '';

UPDATE medications SET price = 0.00 WHERE price IS NULL;
UPDATE medications SET stock = 0 WHERE stock IS NULL;
UPDATE medications SET specification = '常规规格' WHERE specification IS NULL OR specification = '';

UPDATE pharmacies SET location = CONCAT('门诊药房', pharmacy_id) WHERE location IS NULL OR location = '';
UPDATE pharmacies SET contact = CONCAT('010-2000', LPAD(pharmacy_id, 4, '0')) WHERE contact IS NULL OR contact = '';

UPDATE d_account SET login_status = '未登录' WHERE login_status IS NULL OR login_status = '';
UPDATE n_account SET login_status = '未登录' WHERE login_status IS NULL OR login_status = '';
UPDATE p_account SET login_status = '未登录' WHERE login_status IS NULL OR login_status = '';
UPDATE admin_account SET login_status = '未登录' WHERE login_status IS NULL OR login_status = '';

UPDATE appointments a
JOIN doctors d ON d.doctor_id = a.doctor_id
SET a.department_id = d.department_id
WHERE a.department_id IS NULL;
UPDATE appointments SET status = '待就诊' WHERE status IS NULL OR status = '';

UPDATE admission_records SET ward_id = 1 WHERE ward_id IS NULL;
UPDATE admission_records SET admission_date = '2026-01-01 09:00:00' WHERE admission_date IS NULL;
UPDATE admission_records SET admission_reason = '住院观察' WHERE admission_reason IS NULL OR admission_reason = '';
UPDATE admission_records SET status = IF(discharge_date IS NULL, '住院中', '已出院') WHERE status IS NULL OR status = '';

UPDATE medical_records SET record_date = '2026-01-01 09:30:00' WHERE record_date IS NULL;
UPDATE medical_records SET diagnosis = '常规诊疗记录' WHERE diagnosis IS NULL OR diagnosis = '';
UPDATE medical_records SET status = '已完成' WHERE status IS NULL OR status = '';

UPDATE medication_orders mo
JOIN doctors d ON d.doctor_id = mo.doctor_id
SET mo.department_id = d.department_id
WHERE mo.department_id IS NULL;
UPDATE medication_orders SET pharmacy_id = 1 WHERE pharmacy_id IS NULL;
UPDATE medication_orders SET order_date = '2026-01-01 10:00:00' WHERE order_date IS NULL;
UPDATE medication_orders SET order_price = 0.00 WHERE order_price IS NULL;
UPDATE medication_orders SET total_price = order_price WHERE total_price IS NULL;
UPDATE medication_orders SET status = '待取药' WHERE status IS NULL OR status = '';
UPDATE medication_orders SET pickup_status = '未取药' WHERE pickup_status IS NULL OR pickup_status = '';

UPDATE order_detail SET quantity = 1 WHERE quantity IS NULL OR quantity <= 0;
UPDATE order_detail SET subtotal = 0.00 WHERE subtotal IS NULL;

UPDATE check_in_records SET status = '已签到' WHERE status IS NULL OR status = '';
UPDATE admission_nurse_relations SET assigned_at = '2026-01-01 09:00:00' WHERE assigned_at IS NULL;
UPDATE admission_nurse_relations SET status = '在护' WHERE status IS NULL OR status = '';
UPDATE nursing_records SET care_time = '2026-01-01 09:00:00' WHERE care_time IS NULL;

UPDATE appointments SET appointment_date = DATE_ADD(appointment_date, INTERVAL 1 YEAR) WHERE YEAR(appointment_date) = 2025;
UPDATE appointments_cancelled SET appointment_date = DATE_ADD(appointment_date, INTERVAL 1 YEAR) WHERE YEAR(appointment_date) = 2025;
UPDATE admission_records SET admission_date = DATE_ADD(admission_date, INTERVAL 1 YEAR) WHERE YEAR(admission_date) = 2025;
UPDATE admission_records SET discharge_date = DATE_ADD(discharge_date, INTERVAL 1 YEAR) WHERE discharge_date IS NOT NULL AND YEAR(discharge_date) = 2025;
UPDATE medical_records SET record_date = DATE_ADD(record_date, INTERVAL 1 YEAR) WHERE YEAR(record_date) = 2025;
UPDATE medical_records SET end_at = DATE_ADD(end_at, INTERVAL 1 YEAR) WHERE end_at IS NOT NULL AND YEAR(end_at) = 2025;
UPDATE medication_orders SET order_date = DATE_ADD(order_date, INTERVAL 1 YEAR) WHERE YEAR(order_date) = 2025;
UPDATE medication_orders SET pickup_time = DATE_ADD(pickup_time, INTERVAL 1 YEAR) WHERE pickup_time IS NOT NULL AND YEAR(pickup_time) = 2025;
UPDATE check_in_records SET check_in_date = DATE_ADD(check_in_date, INTERVAL 1 YEAR) WHERE YEAR(check_in_date) = 2025;
UPDATE check_in_records SET check_in_time = DATE_ADD(check_in_time, INTERVAL 1 YEAR) WHERE YEAR(check_in_time) = 2025;
UPDATE admission_nurse_relations SET assigned_at = DATE_ADD(assigned_at, INTERVAL 1 YEAR) WHERE YEAR(assigned_at) = 2025;
UPDATE nursing_records SET care_time = DATE_ADD(care_time, INTERVAL 1 YEAR) WHERE YEAR(care_time) = 2025;

-- 合理的非空约束：只约束业务必填项，保留出院时间、取药护士、住院关联等可空字段。
ALTER TABLE department
    MODIFY COLUMN name VARCHAR(100) NOT NULL,
    MODIFY COLUMN location VARCHAR(100) NOT NULL,
    MODIFY COLUMN contact VARCHAR(100) NOT NULL;

ALTER TABLE wards
    MODIFY COLUMN type VARCHAR(100) NOT NULL,
    MODIFY COLUMN location VARCHAR(100) NOT NULL,
    MODIFY COLUMN total_capacity INT NOT NULL DEFAULT 10,
    MODIFY COLUMN available_beds INT NOT NULL DEFAULT 10,
    MODIFY COLUMN cost DECIMAL(10,2) NOT NULL DEFAULT 0.00;

ALTER TABLE patients
    MODIFY COLUMN name VARCHAR(100) NOT NULL,
    MODIFY COLUMN age INT NOT NULL,
    MODIFY COLUMN gender VARCHAR(10) NOT NULL,
    MODIFY COLUMN contact VARCHAR(100) NOT NULL,
    MODIFY COLUMN id_card VARCHAR(18) NOT NULL;

ALTER TABLE doctors
    MODIFY COLUMN department_id BIGINT NOT NULL,
    MODIFY COLUMN name VARCHAR(100) NOT NULL,
    MODIFY COLUMN age INT NOT NULL,
    MODIFY COLUMN gender VARCHAR(10) NOT NULL,
    MODIFY COLUMN contact VARCHAR(100) NOT NULL,
    MODIFY COLUMN id_card VARCHAR(18) NOT NULL;

ALTER TABLE nurses
    MODIFY COLUMN department_id BIGINT NOT NULL,
    MODIFY COLUMN name VARCHAR(100) NOT NULL,
    MODIFY COLUMN age INT NOT NULL,
    MODIFY COLUMN gender VARCHAR(10) NOT NULL,
    MODIFY COLUMN contact VARCHAR(100) NOT NULL,
    MODIFY COLUMN id_card VARCHAR(18) NOT NULL;

ALTER TABLE medications
    MODIFY COLUMN name VARCHAR(100) NOT NULL,
    MODIFY COLUMN price DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    MODIFY COLUMN stock INT NOT NULL DEFAULT 0,
    MODIFY COLUMN specification VARCHAR(100) NOT NULL;

ALTER TABLE pharmacies
    MODIFY COLUMN name VARCHAR(100) NOT NULL,
    MODIFY COLUMN location VARCHAR(100) NOT NULL,
    MODIFY COLUMN contact VARCHAR(100) NOT NULL;

ALTER TABLE appointments
    MODIFY COLUMN patient_id BIGINT NOT NULL,
    MODIFY COLUMN doctor_id BIGINT NOT NULL,
    MODIFY COLUMN department_id BIGINT NOT NULL,
    MODIFY COLUMN appointment_date DATETIME NOT NULL,
    MODIFY COLUMN status VARCHAR(20) NOT NULL DEFAULT '待就诊';

ALTER TABLE admission_records
    MODIFY COLUMN patient_id BIGINT NOT NULL,
    MODIFY COLUMN ward_id BIGINT NOT NULL,
    MODIFY COLUMN admission_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    MODIFY COLUMN admission_reason VARCHAR(500) NOT NULL,
    MODIFY COLUMN status VARCHAR(20) NOT NULL DEFAULT '住院中';

ALTER TABLE medical_records
    MODIFY COLUMN patient_id BIGINT NOT NULL,
    MODIFY COLUMN doctor_id BIGINT NOT NULL,
    MODIFY COLUMN record_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    MODIFY COLUMN diagnosis VARCHAR(500) NOT NULL,
    MODIFY COLUMN status VARCHAR(20) NOT NULL DEFAULT '已完成';

ALTER TABLE medication_orders
    MODIFY COLUMN patient_id BIGINT NOT NULL,
    MODIFY COLUMN doctor_id BIGINT NOT NULL,
    MODIFY COLUMN department_id BIGINT NOT NULL,
    MODIFY COLUMN pharmacy_id BIGINT NOT NULL,
    MODIFY COLUMN order_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    MODIFY COLUMN order_price DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    MODIFY COLUMN total_price DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    MODIFY COLUMN status VARCHAR(20) NOT NULL DEFAULT '待取药',
    MODIFY COLUMN pickup_status VARCHAR(20) NOT NULL DEFAULT '未取药';

ALTER TABLE order_detail
    MODIFY COLUMN order_id BIGINT NOT NULL,
    MODIFY COLUMN medication_id BIGINT NOT NULL,
    MODIFY COLUMN quantity INT NOT NULL DEFAULT 1,
    MODIFY COLUMN subtotal DECIMAL(10,2) NOT NULL DEFAULT 0.00;

ALTER TABLE check_in_records
    MODIFY COLUMN appointment_id BIGINT NOT NULL,
    MODIFY COLUMN patient_id BIGINT NOT NULL,
    MODIFY COLUMN doctor_id BIGINT NOT NULL,
    MODIFY COLUMN nurse_id BIGINT NOT NULL,
    MODIFY COLUMN check_in_date DATE NOT NULL,
    MODIFY COLUMN sequence_no INT NOT NULL,
    MODIFY COLUMN check_in_time DATETIME NOT NULL,
    MODIFY COLUMN status VARCHAR(20) NOT NULL DEFAULT '已签到';

ALTER TABLE admission_nurse_relations
    MODIFY COLUMN admission_id BIGINT NOT NULL,
    MODIFY COLUMN nurse_id BIGINT NOT NULL,
    MODIFY COLUMN assigned_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    MODIFY COLUMN status VARCHAR(20) NOT NULL DEFAULT '在护';

ALTER TABLE nursing_records
    MODIFY COLUMN admission_id BIGINT NOT NULL,
    MODIFY COLUMN nurse_id BIGINT NOT NULL,
    MODIFY COLUMN patient_id BIGINT NOT NULL,
    MODIFY COLUMN care_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    MODIFY COLUMN content VARCHAR(1000) NOT NULL;

ALTER TABLE d_account
    MODIFY COLUMN doctor_id BIGINT NOT NULL,
    MODIFY COLUMN username VARCHAR(50) NOT NULL,
    MODIFY COLUMN password VARCHAR(100) NOT NULL,
    MODIFY COLUMN login_status VARCHAR(20) NOT NULL DEFAULT '未登录';

ALTER TABLE n_account
    MODIFY COLUMN nurse_id BIGINT NOT NULL,
    MODIFY COLUMN username VARCHAR(50) NOT NULL,
    MODIFY COLUMN password VARCHAR(100) NOT NULL,
    MODIFY COLUMN login_status VARCHAR(20) NOT NULL DEFAULT '未登录';

ALTER TABLE p_account
    MODIFY COLUMN patient_id BIGINT NOT NULL,
    MODIFY COLUMN username VARCHAR(50) NOT NULL,
    MODIFY COLUMN password VARCHAR(100) NOT NULL,
    MODIFY COLUMN login_status VARCHAR(20) NOT NULL DEFAULT '未登录';

ALTER TABLE admin_account
    MODIFY COLUMN username VARCHAR(50) NOT NULL,
    MODIFY COLUMN password VARCHAR(100) NOT NULL,
    MODIFY COLUMN name VARCHAR(100) NOT NULL,
    MODIFY COLUMN login_status VARCHAR(20) NOT NULL DEFAULT '未登录';

SET FOREIGN_KEY_CHECKS = 1;
