USE emr;
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- Rich demo data uses the 20000 id segment. Re-running this script restores
-- the same coherent dataset without deleting user-created business records.
DELETE FROM order_detail
WHERE order_id BETWEEN 20001 AND 20080
   OR detail_id BETWEEN 200000 AND 200999;

DELETE FROM medication_orders
WHERE order_id BETWEEN 20001 AND 20080;

DELETE FROM nursing_records
WHERE admission_id BETWEEN 20001 AND 20080
   OR record_id BETWEEN 300000 AND 301000;

DELETE FROM admission_nurse_relations
WHERE admission_id BETWEEN 20001 AND 20080
   OR relation_id BETWEEN 300000 AND 301000;

DELETE FROM check_in_records
WHERE appointment_id BETWEEN 20001 AND 20080
   OR check_in_id BETWEEN 20001 AND 20080;

DELETE FROM medical_records
WHERE record_id BETWEEN 20001 AND 20080
   OR appointment_id BETWEEN 20001 AND 20080
   OR admission_id BETWEEN 20001 AND 20080;

DELETE FROM admission_records
WHERE admission_id BETWEEN 20001 AND 20080;

DELETE FROM appointments
WHERE appointment_id BETWEEN 20001 AND 20080;

DELETE FROM appointments_cancelled
WHERE appointment_id BETWEEN 20101 AND 20110;

DELETE FROM doctor_nurse_relations
WHERE doctor_id BETWEEN 20001 AND 20032
   OR nurse_id BETWEEN 20001 AND 20032
   OR relation_id BETWEEN 200001 AND 200064;

DELETE FROM d_account
WHERE doctor_id BETWEEN 20001 AND 20032
   OR account_id BETWEEN 20001 AND 20032;

DELETE FROM n_account
WHERE nurse_id BETWEEN 20001 AND 20032
   OR account_id BETWEEN 20001 AND 20032;

DELETE FROM p_account
WHERE patient_id BETWEEN 20001 AND 20080
   OR account_id BETWEEN 20001 AND 20080;

DELETE FROM doctors WHERE doctor_id BETWEEN 20001 AND 20032;
DELETE FROM nurses WHERE nurse_id BETWEEN 20001 AND 20032;
DELETE FROM patients WHERE patient_id BETWEEN 20001 AND 20080;
DELETE FROM medications WHERE medication_id BETWEEN 20001 AND 20020;
DELETE FROM pharmacies WHERE pharmacy_id BETWEEN 20001 AND 20005;

SET FOREIGN_KEY_CHECKS = 1;

-- Normalize core dictionaries used by the generated business chain.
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
(20, '床位服务部', '住院楼1层床位管理处', '010-10000020')
ON DUPLICATE KEY UPDATE
name = VALUES(name),
location = VALUES(location),
contact = VALUES(contact);

INSERT INTO wards (ward_id, type, location, total_capacity, available_beds, cost) VALUES
(1, '内科普通病房', '住院楼A区1层', 24, 18, 120.00),
(2, '外科普通病房', '住院楼A区2层', 22, 16, 140.00),
(3, '儿科病房', '住院楼B区1层', 18, 12, 130.00),
(4, '眼科病房', '住院楼B区2层', 16, 10, 120.00),
(5, '口腔科病房', '住院楼C区1层', 14, 9, 130.00),
(6, '皮肤科病房', '住院楼C区2层', 16, 11, 120.00),
(7, '耳鼻喉科病房', '住院楼D区1层', 18, 12, 130.00),
(8, '妇产科病房', '住院楼D区2层', 20, 14, 160.00),
(9, '神经内科病房', '住院楼E区1层', 22, 15, 160.00),
(10, '心血管科病房', '住院楼E区2层', 24, 15, 180.00),
(11, '肿瘤科病房', '住院楼F区1层', 20, 13, 180.00),
(12, '消化科病房', '住院楼F区2层', 22, 17, 150.00),
(13, '内分泌科病房', '住院楼G区1层', 18, 12, 150.00),
(14, '中医科病房', '住院楼G区2层', 16, 10, 130.00),
(15, '急诊留观病房', '急诊楼2层', 12, 6, 200.00),
(16, '康复科病房', '康复楼3层', 20, 14, 140.00),
(17, '一人间病房', '住院楼H区1层', 10, 7, 260.00),
(18, '二人间病房', '住院楼H区2层', 16, 11, 200.00),
(19, '三人间病房', '住院楼H区3层', 24, 18, 160.00),
(20, '重症观察病房', '住院楼I区1层', 8, 3, 380.00)
ON DUPLICATE KEY UPDATE
type = VALUES(type),
location = VALUES(location),
total_capacity = VALUES(total_capacity),
available_beds = VALUES(available_beds),
cost = VALUES(cost);

INSERT INTO pharmacies (pharmacy_id, name, location, contact) VALUES
(20001, '门诊一药房', '门诊楼1层A区', '010-20000001'),
(20002, '门诊二药房', '门诊楼1层B区', '010-20000002'),
(20003, '住院药房', '住院楼1层', '010-20000003'),
(20004, '急诊药房', '急诊楼1层', '010-20000004'),
(20005, '中药房', '门诊楼14层', '010-20000005');

INSERT INTO medications (medication_id, name, price, stock, specification) VALUES
(20001, '阿莫西林胶囊', 25.30, 320, '0.25g*24粒'),
(20002, '布洛芬缓释胶囊', 18.60, 260, '0.3g*20粒'),
(20003, '对乙酰氨基酚片', 8.20, 420, '0.5g*20片'),
(20004, '奥美拉唑肠溶胶囊', 22.80, 300, '20mg*14粒'),
(20005, '氯雷他定片', 16.50, 240, '10mg*12片'),
(20006, '头孢克洛胶囊', 36.00, 220, '0.25g*12粒'),
(20007, '甲硝唑片', 9.80, 360, '0.2g*21片'),
(20008, '硝酸甘油片', 12.00, 180, '0.5mg*100片'),
(20009, '二甲双胍片', 15.40, 340, '0.5g*30片'),
(20010, '缬沙坦胶囊', 32.60, 210, '80mg*14粒'),
(20011, '蒙脱石散', 19.20, 260, '3g*10袋'),
(20012, '复方甘草片', 10.50, 300, '100片'),
(20013, '左氧氟沙星片', 28.00, 220, '0.5g*6片'),
(20014, '维生素C片', 6.80, 500, '0.1g*100片'),
(20015, '云南白药气雾剂', 48.00, 160, '85g+30g'),
(20016, '玻璃酸钠滴眼液', 35.00, 180, '5ml'),
(20017, '炉甘石洗剂', 14.00, 260, '100ml'),
(20018, '小儿氨酚黄那敏颗粒', 18.80, 300, '10袋'),
(20019, '蒲地蓝消炎片', 24.50, 280, '0.3g*48片'),
(20020, '康复新液', 42.00, 180, '100ml');

INSERT INTO patients (patient_id, name, age, gender, contact, id_card)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 80
)
SELECT
    20000 + n,
    CONCAT('患者', LPAD(n, 3, '0')),
    18 + MOD(n * 7, 62),
    IF(MOD(n, 2) = 0, '女', '男'),
    CONCAT('139', LPAD(n, 8, '0')),
    CONCAT('310101', DATE_FORMAT(DATE_ADD('1968-01-01', INTERVAL n MONTH), '%Y%m%d'), LPAD(n, 4, '0'))
FROM seq;

INSERT INTO p_account (account_id, patient_id, username, password, login_status)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 80
)
SELECT
    20000 + n,
    20000 + n,
    CONCAT('p', LPAD(20000 + n, 6, '0')),
    '123456',
    '未登录'
FROM seq;

INSERT INTO doctors (doctor_id, department_id, name, age, gender, contact, id_card)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 32
)
SELECT
    20000 + n,
    FLOOR((n - 1) / 2) + 1,
    CONCAT(dept.name, IF(MOD(n, 2) = 1, '一', '二')),
    30 + MOD(n * 3, 25),
    IF(MOD(n, 2) = 1, '男', '女'),
    CONCAT('137', LPAD(n, 8, '0')),
    CONCAT('110101', DATE_FORMAT(DATE_ADD('1975-01-01', INTERVAL n MONTH), '%Y%m%d'), LPAD(n, 4, '0'))
FROM seq
JOIN department dept ON dept.department_id = FLOOR((n - 1) / 2) + 1;

INSERT INTO d_account (account_id, doctor_id, username, password, login_status)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 32
)
SELECT
    20000 + n,
    20000 + n,
    CONCAT('dc', LPAD(20000 + n, 6, '0')),
    '123456',
    '未登录'
FROM seq;

INSERT INTO nurses (nurse_id, department_id, name, age, gender, contact, id_card)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 32
)
SELECT
    20000 + n,
    FLOOR((n - 1) / 2) + 1,
    CONCAT(dept.name, '护', IF(MOD(n, 2) = 1, '一', '二')),
    24 + MOD(n * 5, 28),
    IF(MOD(n, 3) = 0, '男', '女'),
    CONCAT('188', LPAD(n, 8, '0')),
    CONCAT('510101', DATE_FORMAT(DATE_ADD('1980-01-01', INTERVAL n MONTH), '%Y%m%d'), LPAD(n, 4, '0'))
FROM seq
JOIN department dept ON dept.department_id = FLOOR((n - 1) / 2) + 1;

INSERT INTO n_account (account_id, nurse_id, username, password, login_status)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 32
)
SELECT
    20000 + n,
    20000 + n,
    CONCAT('nur', LPAD(20000 + n, 6, '0')),
    '123456',
    '未登录'
FROM seq;

INSERT INTO doctor_nurse_relations (relation_id, doctor_id, nurse_id)
WITH RECURSIVE doctors_seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM doctors_seq WHERE n < 32
),
nurse_slot(slot_no) AS (
    SELECT 1 UNION ALL SELECT 2
)
SELECT
    200000 + (d.n - 1) * 2 + s.slot_no,
    20000 + d.n,
    20000 + (FLOOR((d.n - 1) / 2) * 2) + s.slot_no
FROM doctors_seq d
JOIN nurse_slot s;

INSERT INTO appointments (appointment_id, patient_id, doctor_id, department_id, appointment_date, status)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 80
),
base AS (
    SELECT
        n,
        20000 + n AS patient_id,
        20000 + MOD(n - 1, 32) + 1 AS doctor_id,
        MOD(n - 1, 32) + 1 AS doctor_seq,
        FLOOR((n - 1) / 32) + 1 AS visit_round,
        CASE
            WHEN n <= 32 THEN DATE_ADD('2026-05-16 08:00:00', INTERVAL ((n - 1) * 12) MINUTE)
            WHEN n <= 64 THEN DATE_ADD(DATE_ADD('2026-04-18 08:30:00', INTERVAL (n - 33) DAY), INTERVAL (MOD(n, 4) * 30) MINUTE)
            ELSE DATE_ADD(DATE_ADD('2026-05-17 08:30:00', INTERVAL (n - 65) DAY), INTERVAL (MOD(n, 4) * 30) MINUTE)
        END AS appointment_date,
        CASE
            WHEN n <= 32 THEN
                CASE MOD(MOD(n - 1, 32) + 1, 6)
                    WHEN 1 THEN '待就诊'
                    WHEN 2 THEN '已签到'
                    WHEN 3 THEN '就诊中'
                    WHEN 4 THEN '就诊中'
                    WHEN 5 THEN '住院中'
                    ELSE '已完成'
                END
            WHEN n <= 64 THEN
                CASE MOD(MOD(n - 1, 32) + 1, 4)
                    WHEN 0 THEN '已完成'
                    WHEN 1 THEN '住院中'
                    WHEN 2 THEN '已出院'
                    ELSE '已完成'
                END
            ELSE '待就诊'
        END AS status
    FROM seq
)
SELECT
    20000 + n,
    patient_id,
    base.doctor_id,
    d.department_id,
    appointment_date,
    status
FROM base
JOIN doctors d ON d.doctor_id = base.doctor_id;

INSERT INTO check_in_records (check_in_id, appointment_id, patient_id, doctor_id, nurse_id, check_in_date, sequence_no, check_in_time, status)
SELECT
    a.appointment_id,
    a.appointment_id,
    a.patient_id,
    a.doctor_id,
    20000 + ((d.department_id - 1) * 2) + IF(MOD(a.appointment_id, 2) = 0, 2, 1),
    DATE(a.appointment_date),
    ROW_NUMBER() OVER (PARTITION BY a.doctor_id, DATE(a.appointment_date) ORDER BY a.appointment_date),
    DATE_SUB(a.appointment_date, INTERVAL 10 MINUTE),
    CASE
        WHEN a.status = '已签到' THEN '已签到'
        WHEN a.status IN ('就诊中', '住院中') THEN '就诊中'
        ELSE '已完成'
    END
FROM appointments a
JOIN doctors d ON d.doctor_id = a.doctor_id
WHERE a.appointment_id BETWEEN 20001 AND 20080
  AND a.status <> '待就诊';

INSERT INTO admission_records (admission_id, patient_id, ward_id, appointment_id, admission_date, discharge_date, admission_reason, status)
SELECT
    a.appointment_id,
    a.patient_id,
    1 + MOD(a.department_id - 1, 16),
    a.appointment_id,
    DATE_ADD(a.appointment_date, INTERVAL 30 MINUTE),
    IF(a.status = '已出院', DATE_ADD(a.appointment_date, INTERVAL 3 DAY), NULL),
    CONCAT(dept.name, IF(a.status = '已出院', '阶段治疗后出院观察', '住院观察与连续护理')),
    a.status
FROM appointments a
JOIN department dept ON dept.department_id = a.department_id
WHERE a.appointment_id BETWEEN 20001 AND 20080
  AND a.status IN ('住院中', '已出院');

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
        WHEN 14 THEN '慢性疲劳综合调理'
        WHEN 15 THEN '急性发热待查'
        ELSE '康复训练复评'
    END,
    CONCAT('根据', dept.name, '门诊评估，完善检查，按医嘱治疗并预约复查。'),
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
JOIN department dept ON dept.department_id = a.department_id
WHERE a.appointment_id BETWEEN 20001 AND 20080
  AND (
      a.status IN ('住院中', '已完成', '已出院')
      OR (a.status = '就诊中' AND MOD(a.doctor_id - 20000, 6) = 4)
  );

INSERT INTO admission_nurse_relations (relation_id, admission_id, nurse_id, assigned_at, status)
SELECT
    300000 + ROW_NUMBER() OVER (ORDER BY ar.admission_id, s.slot_no),
    ar.admission_id,
    20000 + ((d.department_id - 1) * 2) + s.slot_no,
    ar.admission_date,
    IF(ar.status = '住院中', '在护', '已结束')
FROM admission_records ar
JOIN appointments a ON a.appointment_id = ar.appointment_id
JOIN doctors d ON d.doctor_id = a.doctor_id
JOIN (SELECT 1 AS slot_no UNION ALL SELECT 2) s
WHERE ar.admission_id BETWEEN 20001 AND 20080;

INSERT INTO nursing_records (record_id, admission_id, nurse_id, patient_id, care_time, vital_signs, content)
SELECT
    300000 + (ar.admission_id - 20000) * 10 + s.note_no,
    ar.admission_id,
    20000 + ((d.department_id - 1) * 2) + s.note_no,
    ar.patient_id,
    CASE
        WHEN DATE(ar.admission_date) = '2026-05-16' THEN DATE_ADD(ar.admission_date, INTERVAL (s.note_no * 20) MINUTE)
        ELSE DATE_ADD(ar.admission_date, INTERVAL (s.note_no * 4) HOUR)
    END,
    CONCAT('体温', FORMAT(36.5 + (MOD(ar.admission_id + s.note_no, 8) / 10), 1), '℃，血压', 110 + MOD(ar.admission_id, 18), '/', 70 + MOD(ar.admission_id, 12), 'mmHg'),
    CASE s.note_no
        WHEN 1 THEN CONCAT('完成', dept.name, '入院评估，核对医嘱、过敏史和基础生命体征。')
        ELSE CONCAT('复测生命体征，记录患者主诉，继续执行', dept.name, '护理计划。')
    END
FROM admission_records ar
JOIN appointments a ON a.appointment_id = ar.appointment_id
JOIN doctors d ON d.doctor_id = a.doctor_id
JOIN department dept ON dept.department_id = d.department_id
JOIN (SELECT 1 AS note_no UNION ALL SELECT 2) s
WHERE ar.admission_id BETWEEN 20001 AND 20080;

INSERT INTO medication_orders (order_id, patient_id, doctor_id, department_id, pharmacy_id, appointment_id, medical_record_id, order_date, order_price, total_price, status, pickup_status, pickup_nurse_id, pickup_time)
SELECT
    mr.record_id,
    mr.patient_id,
    mr.doctor_id,
    d.department_id,
    20001 + MOD(d.department_id - 1, 5),
    mr.appointment_id,
    mr.record_id,
    DATE_ADD(mr.record_date, INTERVAL 10 MINUTE),
    0.00,
    0.00,
    CASE
        WHEN mr.status = '已出院' THEN '已完成'
        WHEN mr.status = '已完成' AND MOD(mr.record_id, 2) = 0 THEN '已完成'
        ELSE '待取药'
    END,
    CASE
        WHEN mr.status = '已出院' THEN '已取药'
        WHEN mr.status = '已完成' AND MOD(mr.record_id, 2) = 0 THEN '已取药'
        ELSE '未取药'
    END,
    CASE
        WHEN mr.status = '已出院' OR (mr.status = '已完成' AND MOD(mr.record_id, 2) = 0)
            THEN 20000 + ((d.department_id - 1) * 2) + 1
        ELSE NULL
    END,
    CASE
        WHEN mr.status = '已出院' OR (mr.status = '已完成' AND MOD(mr.record_id, 2) = 0)
            THEN DATE_ADD(mr.record_date, INTERVAL 1 HOUR)
        ELSE NULL
    END
FROM medical_records mr
JOIN doctors d ON d.doctor_id = mr.doctor_id
WHERE mr.record_id BETWEEN 20001 AND 20080;

INSERT INTO order_detail (detail_id, order_id, medication_id, quantity, subtotal)
SELECT
    mo.order_id * 10 + detail_slot.slot_no,
    mo.order_id,
    20001 + MOD(mo.order_id + detail_slot.slot_no, 20),
    detail_slot.quantity,
    ROUND(m.price * detail_slot.quantity, 2)
FROM medication_orders mo
JOIN (
    SELECT 1 AS slot_no, 1 AS quantity
    UNION ALL
    SELECT 2 AS slot_no, 2 AS quantity
) detail_slot
JOIN medications m ON m.medication_id = 20001 + MOD(mo.order_id + detail_slot.slot_no, 20)
WHERE mo.order_id BETWEEN 20001 AND 20080;

UPDATE medication_orders mo
JOIN (
    SELECT order_id, SUM(subtotal) AS total_amount
    FROM order_detail
    WHERE order_id BETWEEN 20001 AND 20080
    GROUP BY order_id
) detail_sum ON detail_sum.order_id = mo.order_id
SET mo.order_price = detail_sum.total_amount,
    mo.total_price = detail_sum.total_amount
WHERE mo.order_id BETWEEN 20001 AND 20080;

-- Order totals are derived data. Reconcile old and rich demo orders from
-- details so the order header cannot disagree with its medication lines.
UPDATE medication_orders mo
JOIN (
    SELECT order_id, SUM(subtotal) AS detail_total
    FROM order_detail
    GROUP BY order_id
) detail_sum ON detail_sum.order_id = mo.order_id
SET mo.order_price = detail_sum.detail_total,
    mo.total_price = detail_sum.detail_total
WHERE mo.order_price <> detail_sum.detail_total
   OR mo.total_price <> detail_sum.detail_total;

INSERT INTO appointments_cancelled (appointment_id, patient_id, doctor_id, department_name, doctor_name, location, appointment_date, status)
WITH RECURSIVE seq(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 10
)
SELECT
    20100 + n,
    20070 + n,
    20000 + MOD(n - 1, 16) + 1,
    dept.name,
    d.name,
    dept.location,
    DATE_ADD('2026-05-10 08:00:00', INTERVAL n HOUR),
    '已取消'
FROM seq
JOIN doctors d ON d.doctor_id = 20000 + MOD(n - 1, 16) + 1
JOIN department dept ON dept.department_id = d.department_id;

ALTER TABLE patients AUTO_INCREMENT = 20100;
ALTER TABLE doctors AUTO_INCREMENT = 20100;
ALTER TABLE nurses AUTO_INCREMENT = 20100;
ALTER TABLE p_account AUTO_INCREMENT = 20100;
ALTER TABLE d_account AUTO_INCREMENT = 20100;
ALTER TABLE n_account AUTO_INCREMENT = 20100;
ALTER TABLE appointments AUTO_INCREMENT = 20100;
ALTER TABLE admission_records AUTO_INCREMENT = 20100;
ALTER TABLE medical_records AUTO_INCREMENT = 20100;
ALTER TABLE medication_orders AUTO_INCREMENT = 20100;
ALTER TABLE order_detail AUTO_INCREMENT = 201000;
ALTER TABLE nursing_records AUTO_INCREMENT = 301000;
ALTER TABLE admission_nurse_relations AUTO_INCREMENT = 301000;
ALTER TABLE doctor_nurse_relations AUTO_INCREMENT = 200100;

SELECT 'rich_patients' AS check_item, COUNT(*) AS check_value FROM patients WHERE patient_id BETWEEN 20001 AND 20080
UNION ALL SELECT 'rich_doctors', COUNT(*) FROM doctors WHERE doctor_id BETWEEN 20001 AND 20032
UNION ALL SELECT 'rich_nurses', COUNT(*) FROM nurses WHERE nurse_id BETWEEN 20001 AND 20032
UNION ALL SELECT 'rich_appointments', COUNT(*) FROM appointments WHERE appointment_id BETWEEN 20001 AND 20080
UNION ALL SELECT 'rich_check_ins', COUNT(*) FROM check_in_records WHERE appointment_id BETWEEN 20001 AND 20080
UNION ALL SELECT 'rich_admissions', COUNT(*) FROM admission_records WHERE admission_id BETWEEN 20001 AND 20080
UNION ALL SELECT 'rich_medical_records', COUNT(*) FROM medical_records WHERE record_id BETWEEN 20001 AND 20080
UNION ALL SELECT 'rich_medication_orders', COUNT(*) FROM medication_orders WHERE order_id BETWEEN 20001 AND 20080
UNION ALL SELECT 'rich_order_details', COUNT(*) FROM order_detail WHERE order_id BETWEEN 20001 AND 20080
UNION ALL SELECT 'rich_nursing_records', COUNT(*) FROM nursing_records WHERE admission_id BETWEEN 20001 AND 20080;

SELECT 'duplicate_patient_doctor_day' AS check_item, COUNT(*) AS check_value
FROM (
    SELECT patient_id, doctor_id, DATE(appointment_date) AS appointment_day, COUNT(*) AS cnt
    FROM appointments
    WHERE appointment_id BETWEEN 20001 AND 20080
      AND status <> '已取消'
    GROUP BY patient_id, doctor_id, DATE(appointment_date)
    HAVING COUNT(*) > 1
) dup
UNION ALL
SELECT 'mismatched_record_appointment', COUNT(*)
FROM medical_records mr
JOIN appointments a ON a.appointment_id = mr.appointment_id
WHERE mr.record_id BETWEEN 20001 AND 20080
  AND (mr.patient_id <> a.patient_id OR mr.doctor_id <> a.doctor_id)
UNION ALL
SELECT 'mismatched_order_total', COUNT(*)
FROM medication_orders mo
JOIN (
    SELECT order_id, SUM(subtotal) AS detail_total
    FROM order_detail
    WHERE order_id BETWEEN 20001 AND 20080
    GROUP BY order_id
) od ON od.order_id = mo.order_id
WHERE mo.order_id BETWEEN 20001 AND 20080
  AND mo.total_price <> od.detail_total
UNION ALL
SELECT 'invalid_2025_dates',
    (SELECT COUNT(*) FROM appointments WHERE YEAR(appointment_date) = 2025)
    + (SELECT COUNT(*) FROM admission_records WHERE YEAR(admission_date) = 2025 OR (discharge_date IS NOT NULL AND YEAR(discharge_date) = 2025))
    + (SELECT COUNT(*) FROM medical_records WHERE YEAR(record_date) = 2025 OR (end_at IS NOT NULL AND YEAR(end_at) = 2025))
    + (SELECT COUNT(*) FROM medication_orders WHERE YEAR(order_date) = 2025 OR (pickup_time IS NOT NULL AND YEAR(pickup_time) = 2025))
    + (SELECT COUNT(*) FROM check_in_records WHERE YEAR(check_in_date) = 2025 OR YEAR(check_in_time) = 2025)
    + (SELECT COUNT(*) FROM nursing_records WHERE YEAR(care_time) = 2025);
