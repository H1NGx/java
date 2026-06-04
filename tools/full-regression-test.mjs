// Allow the same suite to target either the local backend or an explicitly supplied base URL.
const base = process.env.EMR_BASE_URL || 'http://localhost:8080';
const suffix = String(Date.now()).slice(-6);

const MALE = '\u7537';
const FEMALE = '\u5973';
const PENDING_VISIT = '\u5f85\u5c31\u8bca';
const CHECKED_IN = '\u5df2\u7b7e\u5230';
const IN_CONSULTATION = '\u5c31\u8bca\u4e2d';
const ADMITTED = '\u4f4f\u9662\u4e2d';
const COMPLETED = '\u5df2\u5b8c\u6210';
const DISCHARGED = '\u5df2\u51fa\u9662';
const PENDING_PICKUP = '\u5f85\u53d6\u836f';
const PICKED_UP = '\u5df2\u53d6\u836f';
const CLOSED_APPOINTMENT_STATUSES = new Set(['\u5df2\u5b8c\u6210', '\u5df2\u51fa\u9662', '\u5df2\u53d6\u6d88']);

let pass = 0;
let fail = 0;
let mutationCount = 0;

// Track synthetic records so failed runs can still clean up deterministic test data.
const created = {
  departments: [],
  doctors: [],
  nurses: [],
  patients: [],
  drugs: [],
  wards: [],
  pharmacies: []
};

function assert(condition, message) {
  if (!condition) throw new Error(message);
}

function asArray(value) {
  return Array.isArray(value) ? value : [];
}

function ok(result, context) {
  assert(result && result.success === true, `${context}: expected success, got ${JSON.stringify(result)}`);
  return result;
}

function expectedFail(result, context) {
  assert(result && result.success === false, `${context}: expected failure, got ${JSON.stringify(result)}`);
  return result;
}

function arrayOk(result, context, min = 1) {
  assert(Array.isArray(result) && result.length >= min,
    `${context}: expected array length >= ${min}, got ${JSON.stringify(result)}`);
  return result;
}

function nurseQueueRank(status) {
  if (status === IN_CONSULTATION) return 1;
  if (status === CHECKED_IN) return 2;
  if (status === PENDING_VISIT) return 3;
  return 4;
}

function doctorScheduleRank(status) {
  if (status === IN_CONSULTATION) return 1;
  if (status === CHECKED_IN) return 2;
  if (status === ADMITTED) return 3;
  if (status === PENDING_VISIT) return 4;
  return 5;
}

function pad2(value) {
  return String(value).padStart(2, '0');
}

function formatLocalDate(date) {
  return `${date.getFullYear()}-${pad2(date.getMonth() + 1)}-${pad2(date.getDate())}`;
}

function formatLocalDateTime(date) {
  return `${formatLocalDate(date)} ${pad2(date.getHours())}:${pad2(date.getMinutes())}:00`;
}

function futureTodayDateTime(minutesAhead) {
  const now = new Date();
  const target = new Date(now.getTime() + minutesAhead * 60 * 1000);
  assert(formatLocalDate(target) === formatLocalDate(now), 'current time is too late to create a same-day check-in appointment');
  return formatLocalDateTime(target);
}

function futureDateTime(daysAhead, hour = 9, minute = 0) {
  const target = new Date();
  target.setDate(target.getDate() + daysAhead);
  target.setHours(hour, minute, 0, 0);
  return formatLocalDateTime(target);
}

async function step(name, fn) {
  try {
    const value = await fn();
    pass += 1;
    console.log(`PASS ${name}`);
    return value;
  } catch (error) {
    fail += 1;
    console.error(`FAIL ${name}: ${error.message}`);
    throw error;
  }
}

class Client {
  constructor(name) {
    this.name = name;
    this.cookie = '';
  }

  async request(method, path, body) {
    // Reuse the same cookie jar per logical actor so multi-role and authorization checks are realistic.
    const headers = { Accept: 'application/json' };
    if (this.cookie) headers.Cookie = this.cookie;
    const options = { method, headers };
    if (body !== undefined) {
      headers['Content-Type'] = 'application/json';
      options.body = JSON.stringify(body);
    }
    const response = await fetch(base + path, options);
    const setCookie = response.headers.get('set-cookie');
    if (setCookie) {
      const sessionCookie = setCookie.split(';')[0];
      if (sessionCookie) this.cookie = sessionCookie;
    }
    const text = await response.text();
    let data = null;
    if (text) {
      try {
        data = JSON.parse(text);
      } catch (_) {
        throw new Error(`${method} ${path} returned non-JSON ${response.status}: ${text.slice(0, 200)}`);
      }
    }
    if (!response.ok) {
      throw new Error(`${method} ${path} HTTP ${response.status}: ${text.slice(0, 300)}`);
    }
    if (method !== 'GET' && data && data.success === true) {
      mutationCount += 1;
    }
    return data;
  }

  get(path) {
    return this.request('GET', path);
  }

  post(path, body) {
    return this.request('POST', path, body);
  }

  put(path, body) {
    return this.request('PUT', path, body);
  }

  delete(path, body) {
    return this.request('DELETE', path, body);
  }
}

const admin = new Client('admin');
let patientMain = null;
let patientMainPassword = '123456';
let patientMainAppointments = [];

async function cleanupWithAdmin() {
  if (!admin.cookie) return;
  for (const id of patientMainAppointments.reverse()) {
    try { await patientMain.delete(`/api/patient/appointments/${id}`); } catch (_) {}
  }
  for (const id of [...created.doctors].reverse()) {
    try { await admin.delete(`/api/admin/doctors/${id}`); } catch (_) {}
  }
  for (const id of [...created.nurses].reverse()) {
    try { await admin.delete(`/api/admin/nurses/${id}`); } catch (_) {}
  }
  for (const id of [...created.patients].reverse()) {
    try { await admin.delete(`/api/admin/patients/${id}`); } catch (_) {}
  }
  for (const id of [...created.drugs].reverse()) {
    try { await admin.delete(`/api/admin/drugs/${id}`); } catch (_) {}
  }
  for (const id of [...created.wards].reverse()) {
    try { await admin.delete(`/api/admin/wards/${id}`); } catch (_) {}
  }
  for (const id of [...created.pharmacies].reverse()) {
    try { await admin.delete(`/api/admin/pharmacies/${id}`); } catch (_) {}
  }
  for (const id of [...created.departments].reverse()) {
    try { await admin.delete(`/api/admin/departments/${id}`); } catch (_) {}
  }
}

try {
  // Run from public checks into stateful business flows so an early failure prevents deeper mutations.
  await step('public departments read', async () => {
    const departments = arrayOk(await new Client('public').get('/api/auth/departments'), 'department list', 20);
    assert(departments.some(item => item.departmentId === 1), 'department 1 missing');
  });

  await step('public doctors by department read', async () => {
    const doctors = arrayOk(await new Client('public').get('/api/auth/doctors?departmentId=1'), 'doctor list', 1);
    assert(doctors.some(item => item.doctorId === 1), 'rich doctor not visible by department');
  });

  await step('doctor registration blocked', async () => {
    expectedFail(await new Client('public').post('/api/auth/doctor/register', {
      name: `REGTEST_BLOCKED_DOCTOR_${suffix}`,
      departmentId: 1,
      age: 34,
      gender: MALE,
      contact: `1370${suffix}`,
      idCard: `110101198701${suffix.padStart(6, '0')}`,
      password: '123456',
      confirmPassword: '123456'
    }), 'doctor register should be blocked');
  });

  await step('admin staff login', async () => {
    const result = ok(await admin.post('/api/auth/staff/login', { username: 'admin', password: '123456' }), 'admin login');
    assert(result.payload.role === 'admin', 'admin role mismatch');
  });

  await step('admin user info read', async () => {
    const result = ok(await admin.get('/api/auth/user/info'), 'admin user info');
    assert(result.payload.role === 'admin', 'admin user info role mismatch');
  });

  await step('admin summary read', async () => {
    const result = ok(await admin.get('/api/admin/summary'), 'admin summary');
    const summary = result.payload.summary;
    assert(summary.patientCount >= 1000, 'patient count did not include rich seed');
    assert(summary.appointmentCount >= 4000, 'appointment count did not include rich seed');
  });

  await step('same browser multi-role permissions retained', async () => {
    const shared = new Client('shared-browser');
    ok(await shared.post('/api/auth/staff/login', { username: 'admin', password: '123456' }), 'shared admin login');
    ok(await shared.post('/api/auth/patient/login', { username: 'p000001', password: '123456' }), 'shared patient login');
    ok(await shared.get('/api/admin/summary'), 'shared admin summary after patient login');
    ok(await shared.post('/api/auth/staff/login', { username: 'dc000001', password: '123456' }), 'shared doctor login');
    ok(await shared.get('/api/admin/summary'), 'shared admin summary after doctor login');
    const patientAppointments = ok(await shared.get('/api/patient/appointments'), 'shared patient appointments after doctor login');
    assert(asArray(patientAppointments.payload.appointments).some(item => item.patientId === 1),
      'shared retained patient session cannot read patient appointments');
  });

  await step('admin department CRUD', async () => {
    let result = ok(await admin.post('/api/admin/departments', {
      name: `REGTEST_DEPT_${suffix}`,
      location: `REGTEST_LOC_${suffix}`,
      contact: `010-${suffix}`
    }), 'create department');
    const id = result.payload.department.departmentId;
    created.departments.push(id);
    result = ok(await admin.get(`/api/admin/departments?q=${suffix}`), 'query department');
    assert(asArray(result.payload.departments).some(item => item.departmentId === id), 'created department not found');
    ok(await admin.put(`/api/admin/departments/${id}`, {
      name: `REGTEST_DEPT_${suffix}_UPD`,
      location: `REGTEST_LOC_${suffix}_B`,
      contact: `010-${suffix}1`
    }), 'update department');
    ok(await admin.delete(`/api/admin/departments/${id}`), 'delete department');
    created.departments = created.departments.filter(item => item !== id);
  });

  let adminNurseId;
  let adminNurseUsername;
  await step('admin nurse CRUD and password reset', async () => {
    let result = ok(await admin.post('/api/admin/nurses', {
      departmentId: 1,
      name: `REGTEST_NURSE_${suffix}`,
      age: 28,
      gender: FEMALE,
      contact: `1889${suffix}`,
      idCard: `510101199901${suffix.padStart(6, '0')}`,
      password: '123456'
    }), 'create nurse');
    adminNurseId = result.payload.nurse.nurseId;
    adminNurseUsername = result.payload.account.username;
    created.nurses.push(adminNurseId);
    result = ok(await admin.get(`/api/admin/nurses?q=${suffix}`), 'query nurse');
    assert(asArray(result.payload.nurses).some(item => item.nurseId === adminNurseId), 'created nurse not found');
    ok(await admin.put(`/api/admin/nurses/${adminNurseId}`, {
      departmentId: 1,
      name: `REGTEST_NURSE_${suffix}_UPD`,
      age: 29,
      gender: FEMALE,
      contact: `1888${suffix}`,
      idCard: `510101199901${suffix.padStart(6, '0')}`
    }), 'update nurse');
    ok(await admin.put(`/api/admin/nurses/${adminNurseId}/password`, { password: '654321' }), 'reset nurse password');
  });

  let adminDoctorId;
  let adminDoctorUsername;
  await step('admin doctor CRUD, password reset, nurse assignment', async () => {
    let result = ok(await admin.post('/api/admin/doctors', {
      departmentId: 1,
      name: `REGTEST_DOCTOR_${suffix}`,
      age: 36,
      gender: MALE,
      contact: `1379${suffix}`,
      idCard: `110101198801${suffix.padStart(6, '0')}`,
      password: '123456',
      nurseIds: [adminNurseId]
    }), 'create doctor');
    adminDoctorId = result.payload.doctor.doctorId;
    adminDoctorUsername = result.payload.account.username;
    created.doctors.push(adminDoctorId);
    result = ok(await admin.get(`/api/admin/doctors?q=${suffix}`), 'query doctor');
    const doctor = asArray(result.payload.doctors).find(item => item.doctorId === adminDoctorId);
    assert(doctor && asArray(doctor.nurseIds).includes(adminNurseId), 'doctor nurse assignment missing');
    result = ok(await admin.get(`/api/admin/nurses?q=${suffix}`), 'query nurse doctor assignment');
    const assignedNurse = asArray(result.payload.nurses).find(item => item.nurseId === adminNurseId);
    assert(assignedNurse && asArray(assignedNurse.doctorIds).includes(adminDoctorId),
      'nurse doctor assignment missing');
    ok(await admin.put(`/api/admin/nurses/${adminNurseId}`, {
      departmentId: 1,
      name: `REGTEST_NURSE_${suffix}_UPD`,
      age: 29,
      gender: FEMALE,
      contact: `1888${suffix}`,
      idCard: `510101199901${suffix.padStart(6, '0')}`,
      doctorIds: [adminDoctorId]
    }), 'update nurse doctor assignment');
    ok(await admin.put(`/api/admin/doctors/${adminDoctorId}`, {
      departmentId: 1,
      name: `REGTEST_DOCTOR_${suffix}_UPD`,
      age: 37,
      gender: MALE,
      contact: `1378${suffix}`,
      idCard: `110101198801${suffix.padStart(6, '0')}`,
      nurseIds: [adminNurseId]
    }), 'update doctor');
    ok(await admin.put(`/api/admin/doctors/${adminDoctorId}/password`, { password: '654321' }), 'reset doctor password');
  });

  await step('admin doctor and nurse delete', async () => {
    ok(await admin.delete(`/api/admin/doctors/${adminDoctorId}`), 'delete doctor');
    created.doctors = created.doctors.filter(id => id !== adminDoctorId);
    expectedFail(await new Client('admin-deleted-doctor-login').post('/api/auth/staff/login', {
      username: adminDoctorUsername,
      password: '654321'
    }), 'admin-deleted doctor login should fail');
    ok(await admin.delete(`/api/admin/nurses/${adminNurseId}`), 'delete nurse');
    created.nurses = created.nurses.filter(id => id !== adminNurseId);
    expectedFail(await new Client('admin-deleted-nurse-login').post('/api/auth/staff/login', {
      username: adminNurseUsername,
      password: '654321'
    }), 'admin-deleted nurse login should fail');
  });

  await step('admin patient read-only policy', async () => {
    let result = ok(await admin.get(`/api/admin/patients?q=${encodeURIComponent('患者001')}`), 'query patient');
    assert(asArray(result.payload.patients).some(item => item.patientId === 1), 'seed patient not found');
    expectedFail(await admin.post('/api/admin/patients', {
      name: `REGTEST_PATIENT_${suffix}`,
      age: 33,
      gender: MALE,
      contact: `1399${suffix}`,
      idCard: `310101199001${suffix.padStart(6, '0')}`,
      password: '123456'
    }), 'admin cannot create patient');
    expectedFail(await admin.put('/api/admin/patients/1', {
      name: `REGTEST_PATIENT_${suffix}_UPD`,
      age: 34,
      gender: MALE,
      contact: `1398${suffix}`,
      idCard: `310101199001${suffix.padStart(6, '0')}`
    }), 'admin cannot update patient');
    expectedFail(await admin.put('/api/admin/patients/1/password', { password: '654321' }), 'admin cannot reset patient password');
    expectedFail(await admin.delete('/api/admin/patients/1'), 'admin cannot delete patient');
  });

  await step('admin drug CRUD', async () => {
    let result = ok(await admin.post('/api/admin/drugs', {
      name: `REGTEST_DRUG_${suffix}`,
      price: 12.5,
      stock: 90,
      specification: '10/unit'
    }), 'create drug');
    const id = result.payload.drug.medicationId;
    created.drugs.push(id);
    result = ok(await admin.get(`/api/admin/drugs?q=${suffix}`), 'query drug');
    assert(asArray(result.payload.drugs).some(item => item.medicationId === id), 'created drug not found');
    ok(await admin.put(`/api/admin/drugs/${id}`, {
      name: `REGTEST_DRUG_${suffix}_UPD`,
      price: 13.5,
      stock: 100,
      specification: '20/unit'
    }), 'update drug');
    ok(await admin.delete(`/api/admin/drugs/${id}`), 'delete drug');
    created.drugs = created.drugs.filter(item => item !== id);
  });

  await step('admin ward CRUD', async () => {
    let result = ok(await admin.post('/api/admin/wards', {
      type: `REGTEST_WARD_${suffix}`,
      location: `REGTEST_WARD_LOC_${suffix}`,
      totalCapacity: 5,
      availableBeds: 5,
      cost: 99.5
    }), 'create ward');
    const id = result.payload.ward.wardId;
    created.wards.push(id);
    result = ok(await admin.get(`/api/admin/wards?q=${suffix}`), 'query ward');
    assert(asArray(result.payload.wards).some(item => item.wardId === id), 'created ward not found');
    ok(await admin.put(`/api/admin/wards/${id}`, {
      type: `REGTEST_WARD_${suffix}_UPD`,
      location: `REGTEST_WARD_LOC_${suffix}_B`,
      totalCapacity: 6,
      availableBeds: 4,
      cost: 109.5
    }), 'update ward');
    ok(await admin.delete(`/api/admin/wards/${id}`), 'delete ward');
    created.wards = created.wards.filter(item => item !== id);
  });

  await step('admin pharmacy CRUD', async () => {
    let result = ok(await admin.post('/api/admin/pharmacies', {
      name: `REGTEST_PHARMACY_${suffix}`,
      location: `REGTEST_PHARMACY_LOC_${suffix}`,
      contact: `010-3${suffix}`
    }), 'create pharmacy');
    const id = result.payload.pharmacy.pharmacyId;
    created.pharmacies.push(id);
    result = ok(await admin.get(`/api/admin/pharmacies?q=${suffix}`), 'query pharmacy');
    assert(asArray(result.payload.pharmacies).some(item => item.pharmacyId === id), 'created pharmacy not found');
    ok(await admin.put(`/api/admin/pharmacies/${id}`, {
      name: `REGTEST_PHARMACY_${suffix}_UPD`,
      location: `REGTEST_PHARMACY_LOC_${suffix}_B`,
      contact: `010-4${suffix}`
    }), 'update pharmacy');
    ok(await admin.delete(`/api/admin/pharmacies/${id}`), 'delete pharmacy');
    created.pharmacies = created.pharmacies.filter(item => item !== id);
  });

  await step('rich patient medical records and orders read', async () => {
    const patient = new Client('rich-patient');
    ok(await patient.post('/api/auth/patient/login', { username: 'p000006', password: '123456' }), 'rich patient login');
    let result = ok(await patient.get('/api/patient/appointments'), 'patient appointments');
    assert(asArray(result.payload.appointments).length >= 1, 'rich patient appointment missing');
    result = ok(await patient.get('/api/patient/medical-records'), 'patient records');
    const record = asArray(result.payload.records)[0];
    assert(record && record.recordId, 'rich patient record missing');
    ok(await patient.get(`/api/patient/medical-records/${record.recordId}`), 'patient record detail');
    result = ok(await patient.get('/api/patient/drug-orders'), 'patient orders');
    const order = asArray(result.payload.orders)[0];
    assert(order && order.orderId, 'rich patient order missing');
    ok(await patient.get(`/api/patient/drug-orders/${order.orderId}`), 'patient order detail');
    expectedFail(await patient.put(`/api/patient/drug-orders/${order.orderId}/pickup`, {}), 'patient forbidden pickup');
    await patient.post('/api/auth/logout', {});
  });

  await step('patient register/login/profile/appointment CRUD/self delete', async () => {
    patientMain = new Client('patient-main');
    const appointmentDayOne = futureDateTime(7, 9, 0);
    const appointmentDayOneAlt = futureDateTime(7, 10, 0);
    const appointmentDayTwo = futureDateTime(8, 9, 0);
    const appointmentDayTwoDate = appointmentDayTwo.slice(0, 10);
    let result = ok(await patientMain.post('/api/auth/patient/register', {
      name: `REGTEST_SELF_PATIENT_${suffix}`,
      idCard: `320101199501${suffix.padStart(6, '0')}`,
      gender: FEMALE,
      age: 31,
      contact: `1369${suffix}`,
      password: patientMainPassword,
      confirmPassword: patientMainPassword
    }), 'patient register');
    const username = result.payload.username;
    ok(await patientMain.post('/api/auth/patient/login', { username, password: patientMainPassword }), 'registered patient login');
    ok(await patientMain.get('/api/patient/profile'), 'patient profile read');
    patientMainPassword = '654321';
    ok(await patientMain.put('/api/patient/profile', {
      newContact: `1368${suffix}`,
      oldPassword: '123456',
      newPassword: patientMainPassword
    }), 'patient profile update');
    arrayOk(await patientMain.get('/api/patient/wards'), 'patient ward list', 20);
    result = ok(await patientMain.post('/api/patient/appointments', {
      doctorId: 1,
      departmentId: 1,
      appointmentDate: appointmentDayOne
    }), 'patient create appointment');
    const appointmentId = result.payload.appointmentId;
    patientMainAppointments.push(appointmentId);
    expectedFail(await patientMain.post('/api/patient/appointments', {
      doctorId: 1,
      departmentId: 1,
      appointmentDate: appointmentDayOneAlt
    }), 'duplicate patient doctor day rejected');
    result = ok(await patientMain.get('/api/patient/appointments'), 'patient appointment list after create');
    assert(asArray(result.payload.appointments).some(item => item.appointmentId === appointmentId), 'created appointment not listed');
    ok(await patientMain.put(`/api/patient/appointments/${appointmentId}/cancel`, {}), 'patient cancel appointment');
    ok(await patientMain.delete(`/api/patient/appointments/${appointmentId}`), 'patient delete cancelled appointment');
    patientMainAppointments = patientMainAppointments.filter(id => id !== appointmentId);
    result = ok(await patientMain.post('/api/patient/appointments', {
      doctorId: 1,
      departmentId: 1,
      appointmentDate: appointmentDayTwo
    }), 'patient create appointment for admin cancel');
    const adminCancelAppointmentId = result.payload.appointmentId;
    patientMainAppointments.push(adminCancelAppointmentId);
    result = ok(await admin.get(`/api/admin/appointments?status=${encodeURIComponent(PENDING_VISIT)}&departmentId=1&date=${appointmentDayTwoDate}`), 'admin appointment query by status department date');
    assert(asArray(result.payload.appointments).every(item => String(item.appointmentDate).startsWith(appointmentDayTwoDate)),
      'admin appointment date filter returned another date');
    ok(await admin.put(`/api/admin/appointments/${adminCancelAppointmentId}/cancel`, {}), 'admin cancel appointment');
    ok(await patientMain.delete(`/api/patient/appointments/${adminCancelAppointmentId}`), 'patient delete admin-cancelled appointment');
    patientMainAppointments = patientMainAppointments.filter(id => id !== adminCancelAppointmentId);
    ok(await patientMain.delete('/api/patient/profile', { password: patientMainPassword }), 'patient self delete');
  });

  await step('patient self check-in, nurse start/pickup/inpatient nursing', async () => {
    const nurse = new Client('rich-nurse');
    ok(await nurse.post('/api/auth/staff/login', { username: 'nur000001', password: '123456' }), 'nurse login');
    let result = ok(await nurse.get('/api/nurse/profile'), 'nurse profile read');
    assert(result.payload?.nurse?.doctorNames, 'nurse profile missing responsible doctors');
    ok(await nurse.put('/api/nurse/profile', { newContact: `1367${suffix}` }), 'nurse profile update');
    result = ok(await nurse.get('/api/nurse/check-ins/today?date=2026-05-16'), 'nurse selected-date queue');
    const queueRows = asArray(result.payload.appointments);
    assert(queueRows.every(item => [IN_CONSULTATION, CHECKED_IN, PENDING_VISIT].includes(item.status)),
      'nurse check-in queue contains non-queue statuses');
    for (let i = 1; i < queueRows.length; i += 1) {
      const previousRank = nurseQueueRank(queueRows[i - 1].status);
      const currentRank = nurseQueueRank(queueRows[i].status);
      assert(previousRank <= currentRank, 'nurse queue is not sorted by business status');
      if (previousRank === currentRank && queueRows[i - 1].checkInTime && queueRows[i].checkInTime) {
        assert(String(queueRows[i - 1].checkInTime) <= String(queueRows[i].checkInTime),
          'nurse queue same-status rows are not sorted by check-in time');
      }
    }
    const todayAppointmentPatient = new Client('today-check-in-patient');
    ok(await todayAppointmentPatient.post('/api/auth/patient/login', { username: 'p000901', password: '123456' }),
      'today check-in patient login');
    result = ok(await todayAppointmentPatient.post('/api/patient/appointments', {
      doctorId: 1,
      departmentId: 1,
      appointmentDate: futureTodayDateTime(60)
    }), 'patient create today appointment for check-in');
    const pendingAppointment = {
      appointmentId: result.payload.appointmentId,
      patientId: 901,
      doctorId: 1
    };

    const blockedAppointmentPatient = new Client('today-blocked-check-in-patient');
    ok(await blockedAppointmentPatient.post('/api/auth/patient/login', { username: 'p000902', password: '123456' }),
      'today blocked check-in patient login');
    result = ok(await blockedAppointmentPatient.post('/api/patient/appointments', {
      doctorId: 1,
      departmentId: 1,
      appointmentDate: futureTodayDateTime(90)
    }), 'patient create second today appointment for doctor-busy check');
    const blockedAppointment = {
      appointmentId: result.payload.appointmentId,
      patientId: 902,
      doctorId: 1
    };

    expectedFail(await nurse.post(`/api/nurse/check-ins/${pendingAppointment.appointmentId}`, {}), 'nurse cannot check in for patient');
    const checkInPatient = todayAppointmentPatient;
    ok(await checkInPatient.post(`/api/patient/appointments/${pendingAppointment.appointmentId}/check-in`, {}), 'patient self check-in');
    await checkInPatient.post('/api/auth/logout', {});
    ok(await nurse.put(`/api/nurse/check-ins/${pendingAppointment.appointmentId}/start`, {}), 'nurse start consultation');
    const blockedPatient = blockedAppointmentPatient;
    ok(await blockedPatient.post(`/api/patient/appointments/${blockedAppointment.appointmentId}/check-in`, {}), 'blocked patient self check-in');
    await blockedPatient.post('/api/auth/logout', {});
    expectedFail(await nurse.put(`/api/nurse/check-ins/${blockedAppointment.appointmentId}/start`, {}),
      'nurse cannot start second patient while doctor is busy');
    result = ok(await nurse.get('/api/nurse/drug-orders'), 'nurse drug orders');
    const pendingOrder = asArray(result.payload.orders)
      .find(item => item.status === PENDING_PICKUP && item.pickupStatus !== PICKED_UP);
    assert(pendingOrder, 'no pending nurse drug order');
    ok(await nurse.get(`/api/nurse/drug-orders/${pendingOrder.orderId}`), 'nurse drug order detail');
    ok(await nurse.put(`/api/nurse/drug-orders/${pendingOrder.orderId}/pickup`, {}), 'nurse confirm pickup');
    result = ok(await nurse.get('/api/nurse/inpatients'), 'nurse inpatient list');
    const nurseAdmissions = asArray(result.payload.inpatients);
    const inpatient = nurseAdmissions.find(item => item.status === ADMITTED || !item.dischargeDate);
    assert(inpatient && inpatient.admissionId, 'no active inpatient for nurse');
    ok(await nurse.get(`/api/nurse/nursing-records?admissionId=${inpatient.admissionId}`), 'nurse nursing records query');
    ok(await nurse.post('/api/nurse/nursing-records', {
      admissionId: inpatient.admissionId,
      vitalSigns: 'T36.9 BP118/76',
      content: `REGTEST_NURSING_${suffix}`
    }), 'nurse create nursing record');
    result = ok(await nurse.get(`/api/nurse/inpatients?status=${encodeURIComponent(DISCHARGED)}`), 'nurse discharged inpatient list');
    const discharged = asArray(result.payload.inpatients)[0];
    assert(discharged && discharged.admissionId && discharged.dischargeDate, 'no discharged inpatient for nurse');
    ok(await nurse.get(`/api/nurse/nursing-records?admissionId=${discharged.admissionId}`), 'nurse discharged nursing records query');
    expectedFail(await nurse.post('/api/nurse/nursing-records', {
      admissionId: discharged.admissionId,
      vitalSigns: 'T36.8 BP116/75',
      content: `REGTEST_DISCHARGED_NURSING_${suffix}`
    }), 'nurse cannot create nursing record after discharge');
    await nurse.post('/api/auth/logout', {});
  });

  await step('doctor appointments/prescription/complete/discharge/profile', async () => {
    const doctorOne = new Client('doctor-one');
    ok(await doctorOne.post('/api/auth/staff/login', { username: 'dc000001', password: '123456' }), 'doctor one login');
    let result = ok(await doctorOne.get('/api/doctor/profile'), 'doctor profile includes responsible nurse');
    assert(result.payload?.doctor?.nurseNames, 'doctor profile missing responsible nurse');
    result = ok(await doctorOne.get('/api/doctor/appointments'), 'doctor default appointments');
    const defaultAppointments = asArray(result.payload.appointments);
    assert(defaultAppointments.length >= 1, 'doctor default appointment list empty');
    const today = formatLocalDate(new Date());
    assert(defaultAppointments.every(item => String(item.appointmentDate).startsWith(today)),
      'doctor default appointment list contains non-today appointments');
    assert(defaultAppointments.every(item => !CLOSED_APPOINTMENT_STATUSES.has(item.status)),
      'doctor default appointment list contains closed appointments');
    for (let i = 1; i < defaultAppointments.length; i += 1) {
      assert(doctorScheduleRank(defaultAppointments[i - 1].status) <= doctorScheduleRank(defaultAppointments[i].status),
        'doctor default appointment list is not sorted by medical schedule status');
    }
    result = ok(await doctorOne.get('/api/doctor/appointments?date=2026-05-01'), 'doctor past appointments filtered');
    assert(asArray(result.payload.appointments).every(item => !CLOSED_APPOINTMENT_STATUSES.has(item.status)),
      'doctor appointment list contains completed or discharged appointments');
    expectedFail(await doctorOne.post('/api/doctor/drug-orders', {
      patientId: 1,
      appointmentId: 1,
      pharmacyId: 1,
      departmentId: 1,
      drugItems: [{ drugId: 1, quantity: 1 }]
    }), 'completed appointment drug order rejected');
    await doctorOne.post('/api/auth/logout', {});

    const doctor = new Client('rich-doctor');
    ok(await doctor.post('/api/auth/staff/login', { username: 'dc000003', password: '123456' }), 'doctor login');
    result = ok(await doctor.get('/api/doctor/appointments?date=2026-05-16'), 'doctor appointments by date');
    const started = asArray(result.payload.appointments)
      .find(item => item.appointmentId === 2053 && item.status === IN_CONSULTATION);
    assert(started, 'started appointment 2053 not found for doctor');
    result = ok(await doctor.post('/api/doctor/prescriptions', {
      patientId: started.patientId,
      appointmentId: started.appointmentId,
      diagnosis: `REGTEST_DIAG_${suffix}`,
      treatmentPlan: 'outpatient treatment and review',
      prescriptionContent: 'oral medication',
      needAdmission: false
    }), 'doctor create prescription');
    const recordId = result.payload.recordId;
    ok(await doctor.get('/api/doctor/prescriptions'), 'doctor prescription list');
    result = ok(await doctor.get(`/api/doctor/prescriptions/${recordId}`), 'doctor medical detail');
    assert(result.payload && Array.isArray(result.payload.orders) && result.payload.orderDetails && Array.isArray(result.payload.nursingRecords),
      'doctor medical detail missing related collections');
    ok(await doctor.put(`/api/doctor/appointments/${started.appointmentId}/complete`, {}), 'doctor complete appointment');
    expectedFail(await doctor.put(`/api/doctor/appointments/${started.appointmentId}/complete`, {}), 'duplicate complete rejected');
    ok(await doctor.get('/api/doctor/profile'), 'doctor profile read');
    ok(await doctor.put('/api/doctor/profile', { newContact: `1377${suffix}` }), 'doctor profile update');
    await doctor.post('/api/auth/logout', {});

    const dischargeDoctor = new Client('discharge-doctor');
    ok(await dischargeDoctor.post('/api/auth/staff/login', { username: 'dc000004', password: '123456' }), 'discharge doctor login');
    result = ok(await dischargeDoctor.get('/api/doctor/inpatients'), 'doctor inpatient list');
    const inpatient = asArray(result.payload.inpatients)[0];
    assert(inpatient && inpatient.admissionId, 'no inpatient for doctor discharge');
    ok(await dischargeDoctor.put('/api/doctor/discharge', { admissionId: inpatient.admissionId }), 'doctor discharge');
    result = ok(await dischargeDoctor.get('/api/doctor/prescriptions'), 'doctor medical list after discharge');
    const dischargedRecord = asArray(result.payload.prescriptions).find(item => item.admissionId === inpatient.admissionId);
    assert(dischargedRecord, 'doctor cannot see discharged inpatient medical record');
    result = ok(await dischargeDoctor.get(`/api/doctor/prescriptions/${dischargedRecord.recordId}`), 'doctor discharged medical detail');
    assert(result.payload?.admission?.dischargeDate, 'doctor discharged detail missing discharge date');
    assert(Array.isArray(result.payload?.nursingRecords), 'doctor discharged detail missing nursing records');
    await dischargeDoctor.post('/api/auth/logout', {});
  });

  await step('temp doctor drug order CRUD and self delete', async () => {
    const tempOrderPatient = new Client('temp-order-patient');
    let result = ok(await tempOrderPatient.post('/api/auth/patient/register', {
      name: `REGTEST_ORDER_PATIENT_${suffix}`,
      age: 41,
      gender: MALE,
      contact: `1359${suffix}`,
      idCard: `330101198001${suffix.padStart(6, '0')}`,
      password: '123456',
      confirmPassword: '123456'
    }), 'register temp order patient');
    const tempOrderPatientId = result.payload.patientId;
    const tempOrderPatientUsername = result.payload.username;
    result = ok(await admin.post('/api/admin/doctors', {
      departmentId: 1,
      name: `REGTEST_ORDER_DOCTOR_${suffix}`,
      age: 39,
      gender: FEMALE,
      contact: `1376${suffix}`,
      idCard: `120101198201${suffix.padStart(6, '0')}`,
      password: '123456',
      nurseIds: [1]
    }), 'create temp order doctor');
    const doctorId = result.payload.doctor.doctorId;
    const doctorUsername = result.payload.account.username;
    created.doctors.push(doctorId);
    const tempOrderDoctor = new Client('temp-order-doctor');
    ok(await tempOrderDoctor.post('/api/auth/staff/login', {
      username: doctorUsername,
      password: '123456'
    }), 'temp order doctor login');
    arrayOk(await tempOrderDoctor.get('/api/doctor/drugs'), 'doctor drug dictionary', 20);
    arrayOk(await tempOrderDoctor.get('/api/doctor/pharmacies'), 'doctor pharmacy dictionary', 5);
    arrayOk(await tempOrderDoctor.get('/api/doctor/wards'), 'doctor ward dictionary', 1);
    expectedFail(await tempOrderDoctor.post('/api/doctor/drug-orders', {
      patientId: tempOrderPatientId,
      pharmacyId: 1,
      departmentId: 1,
      diagnosis: `REGTEST_ORDER_DIAG_${suffix}`,
      advice: 'temporary outpatient medication advice',
      medicationInstruction: 'take after meals, review if symptoms persist',
      drugItems: [{ drugId: 3, quantity: 1 }]
    }), 'doctor drug order without appointment rejected');
    ok(await tempOrderPatient.post('/api/auth/patient/login', {
      username: tempOrderPatientUsername,
      password: '123456'
    }), 'temp order patient login for appointment');
    result = ok(await tempOrderPatient.post('/api/patient/appointments', {
      doctorId,
      departmentId: 1,
      appointmentDate: futureTodayDateTime(120)
    }), 'temp order patient create today appointment');
    const tempOrderAppointmentId = result.payload.appointmentId;
    ok(await tempOrderPatient.post(`/api/patient/appointments/${tempOrderAppointmentId}/check-in`, {}),
      'temp order patient self check-in');
    await tempOrderPatient.post('/api/auth/logout', {});
    const tempOrderNurse = new Client('temp-order-nurse');
    ok(await tempOrderNurse.post('/api/auth/staff/login', { username: 'nur000001', password: '123456' }),
      'temp order nurse login');
    ok(await tempOrderNurse.put(`/api/nurse/check-ins/${tempOrderAppointmentId}/start`, {}),
      'temp order nurse start consultation');
    await tempOrderNurse.post('/api/auth/logout', {});
    result = ok(await tempOrderDoctor.post('/api/doctor/drug-orders', {
      patientId: tempOrderPatientId,
      appointmentId: tempOrderAppointmentId,
      pharmacyId: 1,
      departmentId: 1,
      diagnosis: `REGTEST_ORDER_DIAG_${suffix}`,
      advice: 'temporary outpatient medication advice',
      medicationInstruction: 'take after meals, review if symptoms persist',
      drugItems: [{ drugId: 3, quantity: 1 }]
    }), 'doctor create drug order');
    const orderId = result.payload.orderId;
    result = ok(await tempOrderDoctor.get('/api/doctor/drug-orders'), 'doctor drug order list');
    assert(asArray(result.payload.orders).some(item => item.orderId === orderId), 'doctor created order not listed');
    ok(await tempOrderDoctor.get(`/api/doctor/drug-orders/${orderId}`), 'doctor drug order detail');
    ok(await tempOrderDoctor.put(`/api/doctor/drug-orders/${orderId}/cancel`, {}), 'doctor cancel drug order');
    ok(await tempOrderDoctor.delete('/api/doctor/profile', { password: '123456' }), 'doctor self delete');
    created.doctors = created.doctors.filter(id => id !== doctorId);
    expectedFail(await new Client('temp-order-deleted-doctor-login').post('/api/auth/staff/login', {
      username: doctorUsername,
      password: '123456'
    }), 'self-deleted doctor login should fail');
    ok(await tempOrderPatient.post('/api/auth/patient/login', {
      username: tempOrderPatientUsername,
      password: '123456'
    }), 'temp order patient login');
    ok(await tempOrderPatient.delete('/api/patient/profile', { password: '123456' }), 'temp order patient self delete');
    expectedFail(await new Client('temp-order-deleted-patient-login').post('/api/auth/patient/login', {
      username: tempOrderPatientUsername,
      password: '123456'
    }), 'self-deleted patient login should fail');
  });

  await step('busy account self delete preserves history and disables login', async () => {
    const busyDoctor = new Client('busy-doctor-delete');
    ok(await busyDoctor.post('/api/auth/staff/login', { username: 'dc000100', password: '123456' }), 'busy doctor login');
    ok(await busyDoctor.delete('/api/doctor/profile', { password: '123456' }), 'busy doctor self delete');
    expectedFail(await new Client('busy-doctor-login-after-delete').post('/api/auth/staff/login', {
      username: 'dc000100',
      password: '123456'
    }), 'busy doctor login should fail after delete');
    const dept20Doctors = await new Client('public-after-doctor-delete').get('/api/auth/doctors?departmentId=20');
    assert(asArray(dept20Doctors).every(item => item.doctorId !== 100), 'deleted doctor still available for appointment');

    const busyPatient = new Client('busy-patient-delete');
    ok(await busyPatient.post('/api/auth/patient/login', { username: 'p001000', password: '123456' }), 'busy patient login');
    ok(await busyPatient.delete('/api/patient/profile', { password: '123456' }), 'busy patient self delete');
    expectedFail(await new Client('busy-patient-login-after-delete').post('/api/auth/patient/login', {
      username: 'p001000',
      password: '123456'
    }), 'busy patient login should fail after delete');

    const busyNurse = new Client('busy-nurse-delete');
    ok(await busyNurse.post('/api/auth/staff/login', { username: 'nur000060', password: '123456' }), 'busy nurse login');
    ok(await busyNurse.delete('/api/nurse/profile', { password: '123456' }), 'busy nurse self delete');
    expectedFail(await new Client('busy-nurse-login-after-delete').post('/api/auth/staff/login', {
      username: 'nur000060',
      password: '123456'
    }), 'busy nurse login should fail after delete');
  });

  await step('admin logout', async () => {
    ok(await admin.post('/api/auth/logout', {}), 'admin logout');
  });
} finally {
  await cleanupWithAdmin().catch(error => console.error(`cleanup warning: ${error.message}`));
}

assert(mutationCount >= 20, `expected at least 20 successful state-changing requests, got ${mutationCount}`);
console.log(JSON.stringify({ pass, fail, suffix }, null, 2));
console.log(JSON.stringify({ mutationCount }, null, 2));
if (fail > 0) process.exit(1);
