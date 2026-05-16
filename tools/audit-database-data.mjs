import { spawnSync } from 'node:child_process';

const config = {
  host: process.env.EMR_DB_HOST || '127.0.0.1',
  port: process.env.EMR_DB_PORT || '3306',
  user: process.env.EMR_DB_USER || 'root',
  password: process.env.EMR_DB_PASSWORD || '123456',
  database: process.env.EMR_DB_NAME || 'emr'
};

function mysql(query) {
  const args = [
    `--host=${config.host}`,
    `--port=${config.port}`,
    `--user=${config.user}`,
    `--password=${config.password}`,
    '--default-character-set=utf8mb4',
    '--batch',
    '--raw',
    '--skip-column-names',
    config.database
  ];

  const result = spawnSync('mysql', args, {
    input: query,
    encoding: 'utf8',
    windowsHide: true
  });

  if (result.status !== 0) {
    process.stderr.write(result.stderr || result.stdout);
    process.exit(result.status || 1);
  }

  return result.stdout.trim();
}

function rows(output) {
  if (!output) return [];
  return output.split(/\r?\n/).map(line => line.split('\t'));
}

const mojibake = [
  '鍐', '绉', '鐢', '寰', '宸', '灏', '浣', '鈩',
  '鎮', '妤', '璇', '楂', '闂', '鍖'
];

function mojibakePredicate(expression) {
  return mojibake.map(token => `${expression} LIKE '%${token}%'`).join(' OR ');
}

const textChecks = [
  `(SELECT COUNT(*) FROM department WHERE ${mojibakePredicate("CONCAT_WS(' ', name, location, contact)")})`,
  `(SELECT COUNT(*) FROM patients WHERE ${mojibakePredicate("CONCAT_WS(' ', name, gender, contact, id_card)")})`,
  `(SELECT COUNT(*) FROM doctors WHERE ${mojibakePredicate("CONCAT_WS(' ', name, gender, contact, id_card)")})`,
  `(SELECT COUNT(*) FROM nurses WHERE ${mojibakePredicate("CONCAT_WS(' ', name, gender, contact, id_card)")})`,
  `(SELECT COUNT(*) FROM medications WHERE ${mojibakePredicate("CONCAT_WS(' ', name, specification)")})`,
  `(SELECT COUNT(*) FROM pharmacies WHERE ${mojibakePredicate("CONCAT_WS(' ', name, location, contact)")})`,
  `(SELECT COUNT(*) FROM medical_records WHERE ${mojibakePredicate("CONCAT_WS(' ', diagnosis, treatment_plan, prescription_content, status)")})`,
  `(SELECT COUNT(*) FROM nursing_records WHERE ${mojibakePredicate("CONCAT_WS(' ', vital_signs, content)")})`
];

const issueSql = `
SELECT 'scale_department_mismatch' AS check_item, IF(COUNT(*) = 20, 0, 1) AS bad_count FROM department
UNION ALL SELECT 'scale_ward_mismatch', IF(COUNT(*) = 40, 0, 1) FROM wards
UNION ALL SELECT 'scale_patient_mismatch', IF(COUNT(*) = 1000, 0, 1) FROM patients
UNION ALL SELECT 'scale_doctor_mismatch', IF(COUNT(*) = 100, 0, 1) FROM doctors
UNION ALL SELECT 'scale_nurse_mismatch', IF(COUNT(*) = 60, 0, 1) FROM nurses
UNION ALL SELECT 'scale_pharmacy_mismatch', IF(COUNT(*) = 10, 0, 1) FROM pharmacies
UNION ALL SELECT 'scale_medication_mismatch', IF(COUNT(*) = 80, 0, 1) FROM medications
UNION ALL SELECT 'scale_appointment_mismatch', IF(COUNT(*) = 4000, 0, 1) FROM appointments
UNION ALL SELECT 'scale_cancelled_appointment_mismatch', IF(COUNT(*) = 1000, 0, 1) FROM appointments_cancelled
UNION ALL SELECT 'scale_check_in_mismatch', IF(COUNT(*) = 2800, 0, 1) FROM check_in_records
UNION ALL SELECT 'scale_admission_mismatch', IF(COUNT(*) = 650, 0, 1) FROM admission_records
UNION ALL SELECT 'scale_medical_record_mismatch', IF(COUNT(*) = 2500, 0, 1) FROM medical_records
UNION ALL SELECT 'scale_medication_order_mismatch', IF(COUNT(*) = 2500, 0, 1) FROM medication_orders
UNION ALL SELECT 'scale_order_detail_mismatch', IF(COUNT(*) = 7500, 0, 1) FROM order_detail
UNION ALL SELECT 'scale_nursing_record_mismatch', IF(COUNT(*) = 1950, 0, 1) FROM nursing_records
UNION ALL SELECT 'scale_doctor_nurse_relation_mismatch', IF(COUNT(*) = 100, 0, 1) FROM doctor_nurse_relations
UNION ALL SELECT 'scale_admission_nurse_relation_mismatch', IF(COUNT(*) = 1950, 0, 1) FROM admission_nurse_relations
UNION ALL SELECT 'bad_department_required_fields', COUNT(*) FROM department WHERE name IS NULL OR TRIM(name) = '' OR location IS NULL OR TRIM(location) = '' OR contact IS NULL OR TRIM(contact) = ''
UNION ALL SELECT 'bad_ward_required_fields', COUNT(*) FROM wards WHERE type IS NULL OR TRIM(type) = '' OR location IS NULL OR TRIM(location) = '' OR total_capacity IS NULL OR available_beds IS NULL OR cost IS NULL
UNION ALL SELECT 'bad_patient_required_fields', COUNT(*) FROM patients WHERE name IS NULL OR TRIM(name) = '' OR age IS NULL OR gender IS NULL OR TRIM(gender) = '' OR contact IS NULL OR TRIM(contact) = '' OR id_card IS NULL OR TRIM(id_card) = ''
UNION ALL SELECT 'bad_doctor_required_fields', COUNT(*) FROM doctors WHERE department_id IS NULL OR name IS NULL OR TRIM(name) = '' OR age IS NULL OR gender IS NULL OR TRIM(gender) = '' OR contact IS NULL OR TRIM(contact) = '' OR id_card IS NULL OR TRIM(id_card) = ''
UNION ALL SELECT 'bad_nurse_required_fields', COUNT(*) FROM nurses WHERE department_id IS NULL OR name IS NULL OR TRIM(name) = '' OR age IS NULL OR gender IS NULL OR TRIM(gender) = '' OR contact IS NULL OR TRIM(contact) = '' OR id_card IS NULL OR TRIM(id_card) = ''
UNION ALL SELECT 'bad_pharmacy_required_fields', COUNT(*) FROM pharmacies WHERE name IS NULL OR TRIM(name) = '' OR location IS NULL OR TRIM(location) = '' OR contact IS NULL OR TRIM(contact) = ''
UNION ALL SELECT 'bad_medication_required_fields', COUNT(*) FROM medications WHERE name IS NULL OR TRIM(name) = '' OR price IS NULL OR stock IS NULL OR specification IS NULL OR TRIM(specification) = ''
UNION ALL SELECT 'bad_patient_age_gender_id', COUNT(*) FROM patients WHERE age NOT BETWEEN 0 AND 120 OR gender NOT IN ('男', '女') OR id_card NOT REGEXP '^[0-9]{18}$'
UNION ALL SELECT 'bad_doctor_age_gender_id', COUNT(*) FROM doctors WHERE age NOT BETWEEN 20 AND 75 OR gender NOT IN ('男', '女') OR id_card NOT REGEXP '^[0-9]{18}$'
UNION ALL SELECT 'bad_nurse_age_gender_id', COUNT(*) FROM nurses WHERE age NOT BETWEEN 18 AND 65 OR gender NOT IN ('男', '女') OR id_card NOT REGEXP '^[0-9]{18}$'
UNION ALL SELECT 'bad_phone_format',
    (SELECT COUNT(*) FROM patients WHERE contact NOT REGEXP '^[0-9-]{8,20}$')
    + (SELECT COUNT(*) FROM doctors WHERE contact NOT REGEXP '^[0-9-]{8,20}$')
    + (SELECT COUNT(*) FROM nurses WHERE contact NOT REGEXP '^[0-9-]{8,20}$')
    + (SELECT COUNT(*) FROM pharmacies WHERE contact NOT REGEXP '^[0-9-]{8,20}$')
    + (SELECT COUNT(*) FROM department WHERE contact NOT REGEXP '^[0-9-]{8,20}$')
UNION ALL SELECT 'bad_account_format',
    (SELECT COUNT(*) FROM p_account WHERE username NOT REGEXP '^p[0-9]{6}$' OR LENGTH(username) <> 7 OR username <> CONCAT('p', LPAD(patient_id, 6, '0')))
    + (SELECT COUNT(*) FROM d_account WHERE username NOT REGEXP '^dc[0-9]{6}$' OR LENGTH(username) <> 8 OR username <> CONCAT('dc', LPAD(doctor_id, 6, '0')))
    + (SELECT COUNT(*) FROM n_account WHERE username NOT REGEXP '^nur[0-9]{6}$' OR LENGTH(username) <> 9 OR username <> CONCAT('nur', LPAD(nurse_id, 6, '0')))
UNION ALL SELECT 'bad_account_status',
    (SELECT COUNT(*) FROM p_account WHERE login_status NOT IN ('未登录', '已登录'))
    + (SELECT COUNT(*) FROM d_account WHERE login_status NOT IN ('未登录', '已登录'))
    + (SELECT COUNT(*) FROM n_account WHERE login_status NOT IN ('未登录', '已登录'))
    + (SELECT COUNT(*) FROM admin_account WHERE login_status NOT IN ('未登录', '已登录'))
UNION ALL SELECT 'duplicate_cross_role_username', COUNT(*) FROM (
    SELECT username FROM (
        SELECT username FROM p_account
        UNION ALL SELECT username FROM d_account
        UNION ALL SELECT username FROM n_account
        UNION ALL SELECT username FROM admin_account
    ) u GROUP BY username HAVING COUNT(*) > 1
) dup
UNION ALL SELECT 'invalid_appointment_status', COUNT(*) FROM appointments WHERE status NOT IN ('待就诊', '已签到', '就诊中', '住院中', '已完成', '已出院', '已取消')
UNION ALL SELECT 'invalid_cancelled_status', COUNT(*) FROM appointments_cancelled WHERE status <> '已取消'
UNION ALL SELECT 'invalid_check_in_status', COUNT(*) FROM check_in_records WHERE status NOT IN ('已签到', '就诊中', '已完成')
UNION ALL SELECT 'invalid_admission_status', COUNT(*) FROM admission_records WHERE status NOT IN ('住院中', '已出院')
UNION ALL SELECT 'invalid_medical_record_status', COUNT(*) FROM medical_records WHERE status NOT IN ('就诊中', '住院中', '已完成', '已出院')
UNION ALL SELECT 'invalid_order_status', COUNT(*) FROM medication_orders WHERE status NOT IN ('待取药', '已完成', '已取消') OR pickup_status NOT IN ('未取药', '待取药', '已取药')
UNION ALL SELECT 'invalid_admission_nurse_status', COUNT(*) FROM admission_nurse_relations WHERE status NOT IN ('在护', '已结束')
UNION ALL SELECT 'bad_20260501_20260520_date_scope',
    (SELECT COUNT(*) FROM appointments WHERE appointment_date NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59')
    + (SELECT COUNT(*) FROM appointments_cancelled WHERE appointment_date NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59')
    + (SELECT COUNT(*) FROM check_in_records WHERE check_in_date NOT BETWEEN '2026-05-01' AND '2026-05-20' OR check_in_time NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59')
    + (SELECT COUNT(*) FROM admission_records WHERE admission_date NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59' OR (discharge_date IS NOT NULL AND discharge_date NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59'))
    + (SELECT COUNT(*) FROM medical_records WHERE record_date NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59' OR (end_at IS NOT NULL AND end_at NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59'))
    + (SELECT COUNT(*) FROM medication_orders WHERE order_date NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59' OR (pickup_time IS NOT NULL AND pickup_time NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59'))
    + (SELECT COUNT(*) FROM nursing_records WHERE care_time NOT BETWEEN '2026-05-01 00:00:00' AND '2026-05-20 23:59:59')
UNION ALL SELECT 'bad_numeric_values',
    (SELECT COUNT(*) FROM wards WHERE total_capacity <= 0 OR available_beds < 0 OR available_beds > total_capacity OR cost < 0)
    + (SELECT COUNT(*) FROM medications WHERE price < 0 OR stock < 0)
    + (SELECT COUNT(*) FROM medication_orders WHERE order_price < 0 OR total_price < 0)
    + (SELECT COUNT(*) FROM order_detail WHERE quantity <= 0 OR subtotal < 0)
UNION ALL SELECT 'mojibake_like_text', ${textChecks.join('\n    + ')}
UNION ALL SELECT 'orphan_doctor_department', COUNT(*) FROM doctors d LEFT JOIN department dept ON dept.department_id = d.department_id WHERE dept.department_id IS NULL
UNION ALL SELECT 'orphan_nurse_department', COUNT(*) FROM nurses n LEFT JOIN department dept ON dept.department_id = n.department_id WHERE dept.department_id IS NULL
UNION ALL SELECT 'orphan_patient_account', COUNT(*) FROM p_account pa LEFT JOIN patients p ON p.patient_id = pa.patient_id WHERE p.patient_id IS NULL
UNION ALL SELECT 'orphan_doctor_account', COUNT(*) FROM d_account da LEFT JOIN doctors d ON d.doctor_id = da.doctor_id WHERE d.doctor_id IS NULL
UNION ALL SELECT 'orphan_nurse_account', COUNT(*) FROM n_account na LEFT JOIN nurses n ON n.nurse_id = na.nurse_id WHERE n.nurse_id IS NULL
UNION ALL SELECT 'missing_person_account',
    (SELECT COUNT(*) FROM patients p LEFT JOIN p_account pa ON pa.patient_id = p.patient_id WHERE pa.account_id IS NULL)
    + (SELECT COUNT(*) FROM doctors d LEFT JOIN d_account da ON da.doctor_id = d.doctor_id WHERE da.account_id IS NULL)
    + (SELECT COUNT(*) FROM nurses n LEFT JOIN n_account na ON na.nurse_id = n.nurse_id WHERE na.account_id IS NULL)
UNION ALL SELECT 'orphan_appointment_fk', COUNT(*) FROM appointments a LEFT JOIN patients p ON p.patient_id = a.patient_id LEFT JOIN doctors d ON d.doctor_id = a.doctor_id LEFT JOIN department dept ON dept.department_id = a.department_id WHERE p.patient_id IS NULL OR d.doctor_id IS NULL OR dept.department_id IS NULL
UNION ALL SELECT 'orphan_cancelled_fk', COUNT(*) FROM appointments_cancelled ac LEFT JOIN patients p ON p.patient_id = ac.patient_id LEFT JOIN doctors d ON d.doctor_id = ac.doctor_id WHERE p.patient_id IS NULL OR d.doctor_id IS NULL
UNION ALL SELECT 'orphan_check_in_fk', COUNT(*) FROM check_in_records c LEFT JOIN appointments a ON a.appointment_id = c.appointment_id LEFT JOIN patients p ON p.patient_id = c.patient_id LEFT JOIN doctors d ON d.doctor_id = c.doctor_id LEFT JOIN nurses n ON n.nurse_id = c.nurse_id WHERE a.appointment_id IS NULL OR p.patient_id IS NULL OR d.doctor_id IS NULL OR n.nurse_id IS NULL
UNION ALL SELECT 'orphan_admission_fk', COUNT(*) FROM admission_records ar LEFT JOIN patients p ON p.patient_id = ar.patient_id LEFT JOIN wards w ON w.ward_id = ar.ward_id LEFT JOIN appointments a ON a.appointment_id = ar.appointment_id WHERE p.patient_id IS NULL OR w.ward_id IS NULL OR (ar.appointment_id IS NOT NULL AND a.appointment_id IS NULL)
UNION ALL SELECT 'orphan_medical_record_fk', COUNT(*) FROM medical_records mr LEFT JOIN patients p ON p.patient_id = mr.patient_id LEFT JOIN doctors d ON d.doctor_id = mr.doctor_id LEFT JOIN appointments a ON a.appointment_id = mr.appointment_id LEFT JOIN admission_records ar ON ar.admission_id = mr.admission_id WHERE p.patient_id IS NULL OR d.doctor_id IS NULL OR (mr.appointment_id IS NOT NULL AND a.appointment_id IS NULL) OR (mr.admission_id IS NOT NULL AND ar.admission_id IS NULL)
UNION ALL SELECT 'orphan_medication_order_fk', COUNT(*) FROM medication_orders mo LEFT JOIN patients p ON p.patient_id = mo.patient_id LEFT JOIN doctors d ON d.doctor_id = mo.doctor_id LEFT JOIN department dept ON dept.department_id = mo.department_id LEFT JOIN pharmacies ph ON ph.pharmacy_id = mo.pharmacy_id LEFT JOIN appointments a ON a.appointment_id = mo.appointment_id LEFT JOIN medical_records mr ON mr.record_id = mo.medical_record_id LEFT JOIN nurses n ON n.nurse_id = mo.pickup_nurse_id WHERE p.patient_id IS NULL OR d.doctor_id IS NULL OR dept.department_id IS NULL OR ph.pharmacy_id IS NULL OR (mo.appointment_id IS NOT NULL AND a.appointment_id IS NULL) OR (mo.medical_record_id IS NOT NULL AND mr.record_id IS NULL) OR (mo.pickup_nurse_id IS NOT NULL AND n.nurse_id IS NULL)
UNION ALL SELECT 'orphan_order_detail_fk', COUNT(*) FROM order_detail od LEFT JOIN medication_orders mo ON mo.order_id = od.order_id LEFT JOIN medications m ON m.medication_id = od.medication_id WHERE mo.order_id IS NULL OR m.medication_id IS NULL
UNION ALL SELECT 'orphan_nursing_record_fk', COUNT(*) FROM nursing_records nr LEFT JOIN admission_records ar ON ar.admission_id = nr.admission_id LEFT JOIN nurses n ON n.nurse_id = nr.nurse_id LEFT JOIN patients p ON p.patient_id = nr.patient_id WHERE ar.admission_id IS NULL OR n.nurse_id IS NULL OR p.patient_id IS NULL
UNION ALL SELECT 'orphan_doctor_nurse_relation_fk', COUNT(*) FROM doctor_nurse_relations r LEFT JOIN doctors d ON d.doctor_id = r.doctor_id LEFT JOIN nurses n ON n.nurse_id = r.nurse_id WHERE d.doctor_id IS NULL OR n.nurse_id IS NULL
UNION ALL SELECT 'orphan_admission_nurse_relation_fk', COUNT(*) FROM admission_nurse_relations r LEFT JOIN admission_records ar ON ar.admission_id = r.admission_id LEFT JOIN nurses n ON n.nurse_id = r.nurse_id WHERE ar.admission_id IS NULL OR n.nurse_id IS NULL
UNION ALL SELECT 'bad_doctor_nurse_cardinality', COUNT(*) FROM (SELECT d.doctor_id, COUNT(r.relation_id) c FROM doctors d LEFT JOIN doctor_nurse_relations r ON r.doctor_id = d.doctor_id GROUP BY d.doctor_id HAVING COUNT(r.relation_id) <> 1) x
UNION ALL SELECT 'duplicate_patient_doctor_day', COUNT(*) FROM (SELECT patient_id, doctor_id, DATE(appointment_date) d, COUNT(*) c FROM appointments WHERE status <> '已取消' GROUP BY patient_id, doctor_id, DATE(appointment_date) HAVING COUNT(*) > 1) x
UNION ALL SELECT 'duplicate_patient_day', COUNT(*) FROM (SELECT patient_id, DATE(appointment_date) d, COUNT(*) c FROM appointments WHERE status <> '已取消' GROUP BY patient_id, DATE(appointment_date) HAVING COUNT(*) > 1) x
UNION ALL SELECT 'duplicate_checkin_appointment', COUNT(*) FROM (SELECT appointment_id, COUNT(*) c FROM check_in_records GROUP BY appointment_id HAVING COUNT(*) > 1) x
UNION ALL SELECT 'duplicate_doctor_day_sequence', COUNT(*) FROM (SELECT doctor_id, check_in_date, sequence_no, COUNT(*) c FROM check_in_records GROUP BY doctor_id, check_in_date, sequence_no HAVING COUNT(*) > 1) x
UNION ALL SELECT 'duplicate_relation_pairs',
    (SELECT COUNT(*) FROM (SELECT doctor_id, nurse_id, COUNT(*) c FROM doctor_nurse_relations GROUP BY doctor_id, nurse_id HAVING COUNT(*) > 1) x)
    + (SELECT COUNT(*) FROM (SELECT admission_id, nurse_id, COUNT(*) c FROM admission_nurse_relations GROUP BY admission_id, nurse_id HAVING COUNT(*) > 1) y)
UNION ALL SELECT 'bad_appointment_department', COUNT(*) FROM appointments a JOIN doctors d ON d.doctor_id = a.doctor_id WHERE a.department_id <> d.department_id
UNION ALL SELECT 'bad_cancelled_snapshot', COUNT(*) FROM appointments_cancelled ac JOIN doctors d ON d.doctor_id = ac.doctor_id JOIN department dept ON dept.department_id = d.department_id WHERE ac.doctor_name <> d.name OR ac.department_name <> dept.name OR ac.location <> dept.location
UNION ALL SELECT 'bad_doctor_nurse_department', COUNT(*) FROM doctor_nurse_relations r JOIN doctors d ON d.doctor_id = r.doctor_id JOIN nurses n ON n.nurse_id = r.nurse_id WHERE d.department_id <> n.department_id
UNION ALL SELECT 'bad_checkin_matches_appointment', COUNT(*) FROM check_in_records c JOIN appointments a ON a.appointment_id = c.appointment_id WHERE c.patient_id <> a.patient_id OR c.doctor_id <> a.doctor_id OR c.check_in_date <> DATE(a.appointment_date) OR c.check_in_time >= a.appointment_date
UNION ALL SELECT 'bad_checkin_nurse_department', COUNT(*) FROM check_in_records c JOIN appointments a ON a.appointment_id = c.appointment_id JOIN nurses n ON n.nurse_id = c.nurse_id WHERE n.department_id <> a.department_id
UNION ALL SELECT 'bad_checkin_nurse_relation', COUNT(*) FROM check_in_records c LEFT JOIN doctor_nurse_relations r ON r.doctor_id = c.doctor_id AND r.nurse_id = c.nurse_id WHERE r.relation_id IS NULL
UNION ALL SELECT 'bad_checkin_status_flow', COUNT(*) FROM check_in_records c JOIN appointments a ON a.appointment_id = c.appointment_id WHERE (a.status = '已签到' AND c.status <> '已签到') OR (a.status IN ('就诊中', '住院中') AND c.status <> '就诊中') OR (a.status IN ('已完成', '已出院') AND c.status <> '已完成') OR (a.status IN ('待就诊', '已取消'))
UNION ALL SELECT 'bad_admission_matches_appointment', COUNT(*) FROM admission_records ar JOIN appointments a ON a.appointment_id = ar.appointment_id WHERE ar.patient_id <> a.patient_id OR a.status NOT IN ('住院中', '已出院') OR ar.status <> a.status OR ar.admission_date < a.appointment_date OR (ar.status = '住院中' AND ar.discharge_date IS NOT NULL) OR (ar.status = '已出院' AND (ar.discharge_date IS NULL OR ar.discharge_date <= ar.admission_date))
UNION ALL SELECT 'bad_admission_without_required_appointment', COUNT(*) FROM appointments a LEFT JOIN admission_records ar ON ar.appointment_id = a.appointment_id WHERE a.status IN ('住院中', '已出院') AND ar.admission_id IS NULL
UNION ALL SELECT 'bad_admission_extra_for_non_inpatient', COUNT(*) FROM admission_records ar JOIN appointments a ON a.appointment_id = ar.appointment_id WHERE a.status NOT IN ('住院中', '已出院')
UNION ALL SELECT 'bad_admission_nurse_department', COUNT(*) FROM admission_nurse_relations r JOIN admission_records ar ON ar.admission_id = r.admission_id JOIN appointments a ON a.appointment_id = ar.appointment_id JOIN nurses n ON n.nurse_id = r.nurse_id WHERE n.department_id <> a.department_id
UNION ALL SELECT 'bad_admission_nurse_status', COUNT(*) FROM admission_nurse_relations r JOIN admission_records ar ON ar.admission_id = r.admission_id WHERE (ar.status = '住院中' AND r.status <> '在护') OR (ar.status = '已出院' AND r.status <> '已结束')
UNION ALL SELECT 'bad_nursing_record_matches_admission', COUNT(*) FROM nursing_records nr JOIN admission_records ar ON ar.admission_id = nr.admission_id JOIN admission_nurse_relations r ON r.admission_id = nr.admission_id AND r.nurse_id = nr.nurse_id WHERE nr.patient_id <> ar.patient_id OR nr.care_time < ar.admission_date OR (ar.discharge_date IS NOT NULL AND nr.care_time > ar.discharge_date)
UNION ALL SELECT 'bad_medical_record_matches_appointment', COUNT(*) FROM medical_records mr JOIN appointments a ON a.appointment_id = mr.appointment_id WHERE mr.patient_id <> a.patient_id OR mr.doctor_id <> a.doctor_id OR mr.record_date < a.appointment_date OR mr.status <> a.status OR (mr.admission_id IS NOT NULL AND a.status NOT IN ('住院中', '已出院'))
UNION ALL SELECT 'bad_medical_record_admission_match', COUNT(*) FROM medical_records mr JOIN admission_records ar ON ar.admission_id = mr.admission_id WHERE mr.patient_id <> ar.patient_id OR mr.appointment_id <> ar.appointment_id OR mr.status <> ar.status
UNION ALL SELECT 'bad_record_missing_for_closed_status', COUNT(*) FROM appointments a LEFT JOIN medical_records mr ON mr.appointment_id = a.appointment_id WHERE a.status IN ('住院中', '已完成', '已出院') AND mr.record_id IS NULL
UNION ALL SELECT 'bad_order_matches_record', COUNT(*) FROM medication_orders mo JOIN medical_records mr ON mr.record_id = mo.medical_record_id JOIN doctors d ON d.doctor_id = mo.doctor_id WHERE mo.patient_id <> mr.patient_id OR mo.doctor_id <> mr.doctor_id OR mo.appointment_id <> mr.appointment_id OR mo.department_id <> d.department_id OR mo.order_date < mr.record_date
UNION ALL SELECT 'bad_order_matches_appointment', COUNT(*) FROM medication_orders mo JOIN appointments a ON a.appointment_id = mo.appointment_id WHERE mo.patient_id <> a.patient_id OR mo.doctor_id <> a.doctor_id OR mo.department_id <> a.department_id
UNION ALL SELECT 'bad_order_total', COUNT(*) FROM medication_orders mo LEFT JOIN (SELECT order_id, ROUND(SUM(subtotal), 2) detail_total FROM order_detail GROUP BY order_id) s ON s.order_id = mo.order_id WHERE s.order_id IS NULL OR ROUND(mo.order_price, 2) <> s.detail_total OR ROUND(mo.total_price, 2) <> s.detail_total
UNION ALL SELECT 'bad_order_detail_subtotal', COUNT(*) FROM order_detail od JOIN medications m ON m.medication_id = od.medication_id WHERE ROUND(od.subtotal, 2) <> ROUND(m.price * od.quantity, 2)
UNION ALL SELECT 'bad_order_pickup_flow', COUNT(*) FROM medication_orders mo WHERE (mo.status = '已完成' AND (mo.pickup_status <> '已取药' OR mo.pickup_nurse_id IS NULL OR mo.pickup_time IS NULL OR mo.pickup_time < mo.order_date)) OR (mo.status = '待取药' AND (mo.pickup_status NOT IN ('未取药', '待取药') OR mo.pickup_nurse_id IS NOT NULL OR mo.pickup_time IS NOT NULL)) OR (mo.status = '已取消' AND mo.pickup_status = '已取药')
UNION ALL SELECT 'bad_order_pickup_nurse_department', COUNT(*) FROM medication_orders mo JOIN nurses n ON n.nurse_id = mo.pickup_nurse_id JOIN doctors d ON d.doctor_id = mo.doctor_id WHERE n.department_id <> d.department_id
UNION ALL SELECT 'bad_order_pickup_nurse_relation', COUNT(*) FROM medication_orders mo LEFT JOIN doctor_nurse_relations r ON r.doctor_id = mo.doctor_id AND r.nurse_id = mo.pickup_nurse_id WHERE mo.pickup_nurse_id IS NOT NULL AND r.relation_id IS NULL
UNION ALL SELECT 'bad_ward_available_beds', COUNT(*) FROM wards w LEFT JOIN (SELECT ward_id, COUNT(*) active_count FROM admission_records WHERE status = '住院中' AND discharge_date IS NULL GROUP BY ward_id) a ON a.ward_id = w.ward_id WHERE w.available_beds <> w.total_capacity - COALESCE(a.active_count, 0)
UNION ALL SELECT 'bad_department_staff_count',
    (SELECT COUNT(*) FROM (SELECT department_id FROM doctors GROUP BY department_id HAVING COUNT(*) <> 5) x)
    + (SELECT COUNT(*) FROM (SELECT department_id FROM nurses GROUP BY department_id HAVING COUNT(*) <> 3) y)
    + (SELECT COUNT(*) FROM (SELECT CEIL(ward_id / 2) department_id FROM wards GROUP BY CEIL(ward_id / 2) HAVING COUNT(*) <> 2) z)
UNION ALL SELECT 'patient_without_core_records', COUNT(*) FROM patients p WHERE NOT EXISTS (SELECT 1 FROM appointments a WHERE a.patient_id = p.patient_id) OR NOT EXISTS (SELECT 1 FROM medical_records mr WHERE mr.patient_id = p.patient_id) OR NOT EXISTS (SELECT 1 FROM medication_orders mo WHERE mo.patient_id = p.patient_id) OR NOT EXISTS (SELECT 1 FROM appointments_cancelled ac WHERE ac.patient_id = p.patient_id)
UNION ALL SELECT 'doctor_without_core_records', COUNT(*) FROM doctors d WHERE NOT EXISTS (SELECT 1 FROM appointments a WHERE a.doctor_id = d.doctor_id) OR NOT EXISTS (SELECT 1 FROM medical_records mr WHERE mr.doctor_id = d.doctor_id) OR NOT EXISTS (SELECT 1 FROM medication_orders mo WHERE mo.doctor_id = d.doctor_id) OR NOT EXISTS (SELECT 1 FROM doctor_nurse_relations r WHERE r.doctor_id = d.doctor_id)
UNION ALL SELECT 'nurse_without_core_records', COUNT(*) FROM nurses n WHERE NOT EXISTS (SELECT 1 FROM check_in_records c WHERE c.nurse_id = n.nurse_id) OR NOT EXISTS (SELECT 1 FROM nursing_records nr WHERE nr.nurse_id = n.nurse_id) OR NOT EXISTS (SELECT 1 FROM medication_orders mo WHERE mo.pickup_nurse_id = n.nurse_id) OR NOT EXISTS (SELECT 1 FROM doctor_nurse_relations r WHERE r.nurse_id = n.nurse_id) OR NOT EXISTS (SELECT 1 FROM admission_nurse_relations r2 WHERE r2.nurse_id = n.nurse_id)
UNION ALL SELECT 'patient_without_past_today_future_appointments', COUNT(*) FROM patients p WHERE NOT EXISTS (SELECT 1 FROM appointments a WHERE a.patient_id = p.patient_id AND DATE(a.appointment_date) < '2026-05-16') OR NOT EXISTS (SELECT 1 FROM appointments a WHERE a.patient_id = p.patient_id AND DATE(a.appointment_date) = '2026-05-16') OR NOT EXISTS (SELECT 1 FROM appointments a WHERE a.patient_id = p.patient_id AND DATE(a.appointment_date) > '2026-05-16')
UNION ALL SELECT 'doctor_without_past_today_future_appointments', COUNT(*) FROM doctors d WHERE NOT EXISTS (SELECT 1 FROM appointments a WHERE a.doctor_id = d.doctor_id AND DATE(a.appointment_date) < '2026-05-16') OR NOT EXISTS (SELECT 1 FROM appointments a WHERE a.doctor_id = d.doctor_id AND DATE(a.appointment_date) = '2026-05-16') OR NOT EXISTS (SELECT 1 FROM appointments a WHERE a.doctor_id = d.doctor_id AND DATE(a.appointment_date) > '2026-05-16');
`;

const coverageSql = `
SELECT 'appointments_per_patient' AS metric, MIN(cnt), MAX(cnt), ROUND(AVG(cnt), 2)
FROM (SELECT patient_id, COUNT(*) cnt FROM appointments GROUP BY patient_id) t
UNION ALL SELECT 'appointments_per_doctor', MIN(cnt), MAX(cnt), ROUND(AVG(cnt), 2)
FROM (SELECT doctor_id, COUNT(*) cnt FROM appointments GROUP BY doctor_id) t
UNION ALL SELECT 'records_per_patient', MIN(cnt), MAX(cnt), ROUND(AVG(cnt), 2)
FROM (SELECT p.patient_id, COUNT(mr.record_id) cnt FROM patients p LEFT JOIN medical_records mr ON mr.patient_id = p.patient_id GROUP BY p.patient_id) t
UNION ALL SELECT 'records_per_doctor', MIN(cnt), MAX(cnt), ROUND(AVG(cnt), 2)
FROM (SELECT d.doctor_id, COUNT(mr.record_id) cnt FROM doctors d LEFT JOIN medical_records mr ON mr.doctor_id = d.doctor_id GROUP BY d.doctor_id) t
UNION ALL SELECT 'orders_per_patient', MIN(cnt), MAX(cnt), ROUND(AVG(cnt), 2)
FROM (SELECT p.patient_id, COUNT(mo.order_id) cnt FROM patients p LEFT JOIN medication_orders mo ON mo.patient_id = p.patient_id GROUP BY p.patient_id) t
UNION ALL SELECT 'orders_per_doctor', MIN(cnt), MAX(cnt), ROUND(AVG(cnt), 2)
FROM (SELECT d.doctor_id, COUNT(mo.order_id) cnt FROM doctors d LEFT JOIN medication_orders mo ON mo.doctor_id = d.doctor_id GROUP BY d.doctor_id) t
UNION ALL SELECT 'checkins_per_nurse', MIN(cnt), MAX(cnt), ROUND(AVG(cnt), 2)
FROM (SELECT n.nurse_id, COUNT(c.check_in_id) cnt FROM nurses n LEFT JOIN check_in_records c ON c.nurse_id = n.nurse_id GROUP BY n.nurse_id) t
UNION ALL SELECT 'nursing_records_per_nurse', MIN(cnt), MAX(cnt), ROUND(AVG(cnt), 2)
FROM (SELECT n.nurse_id, COUNT(nr.record_id) cnt FROM nurses n LEFT JOIN nursing_records nr ON nr.nurse_id = n.nurse_id GROUP BY n.nurse_id) t
UNION ALL SELECT 'pickup_orders_per_nurse', MIN(cnt), MAX(cnt), ROUND(AVG(cnt), 2)
FROM (SELECT n.nurse_id, COUNT(mo.order_id) cnt FROM nurses n LEFT JOIN medication_orders mo ON mo.pickup_nurse_id = n.nurse_id GROUP BY n.nurse_id) t
UNION ALL SELECT 'doctor_nurse_relations_per_doctor', MIN(cnt), MAX(cnt), ROUND(AVG(cnt), 2)
FROM (SELECT d.doctor_id, COUNT(r.relation_id) cnt FROM doctors d LEFT JOIN doctor_nurse_relations r ON r.doctor_id = d.doctor_id GROUP BY d.doctor_id) t
UNION ALL SELECT 'admission_nurse_relations_per_admission', MIN(cnt), MAX(cnt), ROUND(AVG(cnt), 2)
FROM (SELECT ar.admission_id, COUNT(r.relation_id) cnt FROM admission_records ar LEFT JOIN admission_nurse_relations r ON r.admission_id = ar.admission_id GROUP BY ar.admission_id) t;
`;

const statusSql = `
SELECT 'appointment_status' AS category, status, COUNT(*) FROM appointments GROUP BY status
UNION ALL SELECT 'order_status', CONCAT(status, '/', pickup_status), COUNT(*) FROM medication_orders GROUP BY status, pickup_status
UNION ALL SELECT 'admission_status', status, COUNT(*) FROM admission_records GROUP BY status
UNION ALL SELECT 'check_in_status', status, COUNT(*) FROM check_in_records GROUP BY status;
`;

const issueRows = rows(mysql(issueSql)).map(([check, bad]) => ({
  check,
  bad: Number(bad)
}));
const failed = issueRows.filter(item => item.bad !== 0);

console.log(`Database data audit: ${issueRows.length} checks`);
if (failed.length > 0) {
  console.error('Failed checks:');
  for (const item of failed) {
    console.error(`  ${item.check}: ${item.bad}`);
  }
  process.exit(1);
}

console.log('All issue checks passed.');
console.log('');
console.log('Coverage metrics (metric, min, max, avg):');
for (const row of rows(mysql(coverageSql))) {
  console.log(`  ${row.join(', ')}`);
}

console.log('');
console.log('Status distribution:');
for (const row of rows(mysql(statusSql))) {
  console.log(`  ${row.join(', ')}`);
}
