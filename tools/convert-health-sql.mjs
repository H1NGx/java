import fs from 'node:fs'
import path from 'node:path'

const repoRoot = process.cwd()
const sourceSqlPath = process.env.ORIGINAL_HEALTH_SQL
  ? path.resolve(process.env.ORIGINAL_HEALTH_SQL)
  : 'D:\\Grade3\\企业级应用开发\\第八组-电子医疗记录系统\\代码与uml图\\health.sql'
const outputSqlPath = path.resolve(repoRoot, 'backend', 'src', 'main', 'resources', 'sql', 'final-database.sql')

const source = fs.readFileSync(sourceSqlPath, 'utf8')

const tables = new Map()

function splitValues(input) {
  const values = []
  let current = ''
  let quote = false
  let depth = 0

  for (let i = 0; i < input.length; i += 1) {
    const char = input[i]
    const next = input[i + 1]

    if (char === "'") {
      current += char
      if (quote && next === "'") {
        current += next
        i += 1
      } else {
        quote = !quote
      }
      continue
    }

    if (!quote) {
      if (char === '(') depth += 1
      if (char === ')') depth -= 1
      if (char === ',' && depth === 0) {
        values.push(current.trim())
        current = ''
        continue
      }
    }

    current += char
  }

  if (current.trim()) values.push(current.trim())
  return values
}

function rawValue(raw) {
  const value = raw.trim()
  const dateMatch = value.match(/^TO_DATE\('([^']+)'/i)
  if (dateMatch) return normalizeDateYear(`${dateMatch[1]} 00:00:00`)
  if (/^null$/i.test(value)) return null
  if (value.startsWith("'") && value.endsWith("'")) {
    return value.slice(1, -1).replace(/''/g, "'")
  }
  return value
}

function normalizeDateYear(value) {
  if (!value) return value
  return String(value).replace(/^\d{4}-/, '2026-')
}

function sqlString(value) {
  if (value === null || value === undefined || value === '') return 'NULL'
  return `'${String(value).replace(/\\/g, '\\\\').replace(/'/g, "''")}'`
}

function sqlNumber(value) {
  if (value === null || value === undefined || value === '') return 'NULL'
  return String(value)
}

function collectRows() {
  const rowPattern = /^\s*INTO\s+(\w+)\s*\(([^)]+)\)\s+VALUES\s*\((.*)\)\s*$/i
  for (const line of source.split(/\r?\n/)) {
    const match = line.match(rowPattern)
    if (!match) continue
    const [, table, columnsText, valuesText] = match
    const columns = columnsText.split(',').map((item) => item.trim())
    const values = splitValues(valuesText).map(rawValue)
    const row = Object.fromEntries(columns.map((column, index) => [column, values[index]]))
    if (!tables.has(table)) tables.set(table, [])
    tables.get(table).push(row)
  }
}

collectRows()

function rowsOf(table) {
  return tables.get(table) ?? []
}

function byId(table, idColumn) {
  return new Map(rowsOf(table).map((row) => [String(row[idColumn]), row]))
}

const doctorsById = byId('doctors', 'doctor_id')
const medicationsById = byId('medications', 'medication_id')
const orderTotals = new Map()
const stockDeduction = new Map()
const orderDetails = []

const orderDetailPattern = /update_order_detail\((\d+),\s*(\d+),\s*(\d+),\s*(\d+)\);/g
for (const match of source.matchAll(orderDetailPattern)) {
  const detailId = Number(match[1])
  const orderId = Number(match[2])
  const medicationId = Number(match[3])
  const quantity = Number(match[4])
  const medication = medicationsById.get(String(medicationId))
  const price = Number(medication?.price ?? 0)
  const subtotal = Number((price * quantity).toFixed(2))

  orderDetails.push({ detailId, orderId, medicationId, quantity, subtotal })
  orderTotals.set(orderId, Number(((orderTotals.get(orderId) ?? 0) + subtotal).toFixed(2)))
  stockDeduction.set(medicationId, (stockDeduction.get(medicationId) ?? 0) + quantity)
}

function insertStatement(table, columns, values) {
  if (!values.length) return ''
  const lines = values.map((row) => `(${row.join(', ')})`)
  return `INSERT INTO ${table} (${columns.join(', ')}) VALUES\n${lines.join(',\n')};\n`
}

function doctorDepartmentId(doctorId) {
  return doctorsById.get(String(doctorId))?.department_id ?? null
}

const schema = `-- ============================================
-- 电子医疗记录系统 (EMRS) MySQL 初始化脚本
-- 数据来源：原项目 health.sql，结构兼容当前 Spring Boot 3 + MyBatis Plus 代码
-- ============================================

CREATE DATABASE IF NOT EXISTS emr DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE emr;
SET NAMES utf8mb4;
SET SESSION sql_mode = '';
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS order_detail;
DROP TABLE IF EXISTS medical_records;
DROP TABLE IF EXISTS medication_orders;
DROP TABLE IF EXISTS appointments_cancelled;
DROP TABLE IF EXISTS appointments;
DROP TABLE IF EXISTS admission_records;
DROP TABLE IF EXISTS d_account;
DROP TABLE IF EXISTS p_account;
DROP TABLE IF EXISTS doctors;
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
    username VARCHAR(50) NOT NULL,
    password VARCHAR(100) NOT NULL,
    login_status VARCHAR(20) DEFAULT '未登录',
    CONSTRAINT fk_d_account_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE p_account (
    account_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL UNIQUE,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(100) NOT NULL,
    login_status VARCHAR(20) DEFAULT '未登录',
    CONSTRAINT fk_p_account_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id)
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
    CONSTRAINT fk_order_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    CONSTRAINT fk_order_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id),
    CONSTRAINT fk_order_department FOREIGN KEY (department_id) REFERENCES department(department_id),
    CONSTRAINT fk_order_pharmacy FOREIGN KEY (pharmacy_id) REFERENCES pharmacies(pharmacy_id),
    CONSTRAINT fk_order_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(appointment_id)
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

`

const sections = []

sections.push(insertStatement(
  'department',
  ['department_id', 'name', 'location', 'contact'],
  rowsOf('department').map((row) => [
    sqlNumber(row.department_id),
    sqlString(row.name),
    sqlString(row.location),
    sqlString(row.contact)
  ])
))

sections.push(insertStatement(
  'wards',
  ['ward_id', 'type', 'location', 'total_capacity', 'available_beds', 'cost'],
  rowsOf('wards').map((row) => [
    sqlNumber(row.ward_id),
    sqlString(row.type),
    sqlString(row.location),
    sqlNumber(row.capacity),
    sqlNumber(row.capacity),
    sqlNumber(row.cost)
  ])
))

sections.push(insertStatement(
  'patients',
  ['patient_id', 'name', 'age', 'gender', 'contact', 'id_card'],
  rowsOf('patients').map((row) => [
    sqlNumber(row.patient_id),
    sqlString(row.name),
    sqlNumber(row.age),
    sqlString(row.gender),
    sqlString(row.contact),
    sqlString(row.id_card)
  ])
))

sections.push(insertStatement(
  'medications',
  ['medication_id', 'name', 'price', 'stock', 'specification'],
  rowsOf('medications').map((row) => {
    const finalStock = Number(row.stock) - (stockDeduction.get(Number(row.medication_id)) ?? 0)
    return [
      sqlNumber(row.medication_id),
      sqlString(row.name),
      sqlNumber(row.price),
      sqlNumber(finalStock),
      sqlString(null)
    ]
  })
))

sections.push(insertStatement(
  'pharmacies',
  ['pharmacy_id', 'name', 'location', 'contact'],
  rowsOf('pharmacies').map((row) => [
    sqlNumber(row.pharmacy_id),
    sqlString(row.name),
    sqlString(row.location),
    sqlString(row.contact)
  ])
))

sections.push(insertStatement(
  'doctors',
  ['doctor_id', 'department_id', 'name', 'age', 'gender', 'contact', 'id_card'],
  rowsOf('doctors').map((row) => [
    sqlNumber(row.doctor_id),
    sqlNumber(row.department_id),
    sqlString(row.name),
    sqlNumber(row.age),
    sqlString(row.gender),
    sqlString(row.contact),
    sqlString(row.id_card)
  ])
))

sections.push(insertStatement(
  'admission_records',
  ['admission_id', 'patient_id', 'ward_id', 'appointment_id', 'admission_date', 'discharge_date', 'admission_reason', 'status'],
  rowsOf('admission_records').map((row) => [
    sqlNumber(row.admission_records_id),
    sqlNumber(row.patient_id),
    sqlNumber(row.ward_id),
    sqlString(null),
    sqlString(row.admission_date),
    sqlString(row.discharge_date),
    sqlString(null),
    sqlString(row.discharge_date ? '已出院' : '住院中')
  ])
))

sections.push(insertStatement(
  'appointments',
  ['appointment_id', 'patient_id', 'doctor_id', 'department_id', 'appointment_date', 'status'],
  rowsOf('appointments').map((row) => [
    sqlNumber(row.appointment_id),
    sqlNumber(row.patient_id),
    sqlNumber(row.doctor_id),
    sqlNumber(doctorDepartmentId(row.doctor_id)),
    sqlString(row.appointment_date),
    sqlString('待就诊')
  ])
))

sections.push(insertStatement(
  'd_account',
  ['account_id', 'doctor_id', 'username', 'password', 'login_status'],
  rowsOf('d_account').map((row) => [
    sqlNumber(row.doctor_id),
    sqlNumber(row.doctor_id),
    sqlString(row.doctor_id),
    sqlString(row.password),
    sqlString('未登录')
  ])
))

sections.push(insertStatement(
  'p_account',
  ['account_id', 'patient_id', 'username', 'password', 'login_status'],
  rowsOf('p_account').map((row) => [
    sqlNumber(row.patient_id),
    sqlNumber(row.patient_id),
    sqlString(row.patient_id),
    sqlString(row.password),
    sqlString('未登录')
  ])
))

sections.push(insertStatement(
  'medication_orders',
  ['order_id', 'patient_id', 'doctor_id', 'department_id', 'pharmacy_id', 'appointment_id', 'medical_record_id', 'order_date', 'order_price', 'total_price', 'status', 'pickup_status'],
  rowsOf('medication_orders').map((row) => {
    const total = orderTotals.get(Number(row.medication_orders_id)) ?? row.total_price
    return [
      sqlNumber(row.medication_orders_id),
      sqlNumber(row.patient_id),
      sqlNumber(row.doctor_id),
      sqlNumber(doctorDepartmentId(row.doctor_id)),
      sqlNumber(row.pharmacy_id),
      sqlString(null),
      sqlString(null),
      sqlString(row.order_date),
      sqlNumber(total),
      sqlNumber(total),
      sqlString('待取药'),
      sqlString('未取药')
    ]
  })
))

sections.push(insertStatement(
  'medical_records',
  ['record_id', 'patient_id', 'doctor_id', 'appointment_id', 'record_date', 'diagnosis', 'treatment_plan', 'prescription_content', 'admission_id', 'status', 'end_at'],
  rowsOf('medical_records').map((row) => [
    sqlNumber(row.medical_records_id),
    sqlNumber(row.patient_id),
    sqlNumber(row.doctor_id),
    sqlString(null),
    sqlString(row.record_date),
    sqlString(row.diagnosis),
    sqlString(null),
    sqlString(null),
    sqlNumber(row.admission_records_id),
    sqlString('已完成'),
    sqlString(row.record_date)
  ])
))

sections.push(insertStatement(
  'order_detail',
  ['detail_id', 'order_id', 'medication_id', 'quantity', 'subtotal'],
  orderDetails.map((row) => [
    sqlNumber(row.detailId),
    sqlNumber(row.orderId),
    sqlNumber(row.medicationId),
    sqlNumber(row.quantity),
    sqlNumber(row.subtotal)
  ])
))

const footer = `
ALTER TABLE department AUTO_INCREMENT = 101;
ALTER TABLE wards AUTO_INCREMENT = 101;
ALTER TABLE patients AUTO_INCREMENT = 101;
ALTER TABLE medications AUTO_INCREMENT = 101;
ALTER TABLE pharmacies AUTO_INCREMENT = 101;
ALTER TABLE doctors AUTO_INCREMENT = 101;
ALTER TABLE admission_records AUTO_INCREMENT = 101;
ALTER TABLE appointments AUTO_INCREMENT = 101;
ALTER TABLE medication_orders AUTO_INCREMENT = 101;
ALTER TABLE medical_records AUTO_INCREMENT = 101;
ALTER TABLE order_detail AUTO_INCREMENT = 101;
`

fs.writeFileSync(outputSqlPath, `${schema}${sections.join('\n')}${footer}`, 'utf8')
console.log(`Generated ${outputSqlPath}`)
