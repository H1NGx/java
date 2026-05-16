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
