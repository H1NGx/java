package com.emr.presentation.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.AdminAccount;
import com.emr.domain.entity.AdmissionNurseRelation;
import com.emr.domain.entity.AdmissionRecord;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.CheckInRecord;
import com.emr.domain.entity.Department;
import com.emr.domain.entity.Doctor;
import com.emr.domain.entity.DoctorAccount;
import com.emr.domain.entity.DoctorNurseRelation;
import com.emr.domain.entity.Drug;
import com.emr.domain.entity.MedicalRecord;
import com.emr.domain.entity.MedicationOrder;
import com.emr.domain.entity.Nurse;
import com.emr.domain.entity.NurseAccount;
import com.emr.domain.entity.NursingRecord;
import com.emr.domain.entity.OrderDetail;
import com.emr.domain.entity.Patient;
import com.emr.domain.entity.PatientAccount;
import com.emr.domain.entity.Pharmacy;
import com.emr.domain.entity.Ward;
import com.emr.infrastructure.mapper.AdminAccountMapper;
import com.emr.infrastructure.mapper.AdmissionRecordMapper;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.AdmissionNurseRelationMapper;
import com.emr.infrastructure.mapper.CheckInRecordMapper;
import com.emr.infrastructure.mapper.DepartmentMapper;
import com.emr.infrastructure.mapper.DoctorAccountMapper;
import com.emr.infrastructure.mapper.DoctorMapper;
import com.emr.infrastructure.mapper.DoctorNurseRelationMapper;
import com.emr.infrastructure.mapper.DrugMapper;
import com.emr.infrastructure.mapper.MedicalRecordMapper;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
import com.emr.infrastructure.mapper.NurseAccountMapper;
import com.emr.infrastructure.mapper.NurseMapper;
import com.emr.infrastructure.mapper.NursingRecordMapper;
import com.emr.infrastructure.mapper.OrderDetailMapper;
import com.emr.infrastructure.mapper.PatientAccountMapper;
import com.emr.infrastructure.mapper.PatientMapper;
import com.emr.infrastructure.mapper.PharmacyMapper;
import com.emr.infrastructure.mapper.WardMapper;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminAccountMapper adminAccountMapper;
    private final DepartmentMapper departmentMapper;
    private final DoctorMapper doctorMapper;
    private final DoctorAccountMapper doctorAccountMapper;
    private final NurseMapper nurseMapper;
    private final NurseAccountMapper nurseAccountMapper;
    private final DoctorNurseRelationMapper doctorNurseRelationMapper;
    private final PatientMapper patientMapper;
    private final PatientAccountMapper patientAccountMapper;
    private final DrugMapper drugMapper;
    private final WardMapper wardMapper;
    private final PharmacyMapper pharmacyMapper;
    private final AppointmentMapper appointmentMapper;
    private final MedicalRecordMapper medicalRecordMapper;
    private final MedicationOrderMapper medicationOrderMapper;
    private final AdmissionRecordMapper admissionRecordMapper;
    private final AdmissionNurseRelationMapper admissionNurseRelationMapper;
    private final CheckInRecordMapper checkInRecordMapper;
    private final NursingRecordMapper nursingRecordMapper;
    private final OrderDetailMapper orderDetailMapper;

    @GetMapping("/summary")
    public ActionResult getSummary(HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;

        long availableBeds = wardMapper.selectList(null).stream()
                .map(Ward::getAvailableBeds)
                .filter(value -> value != null)
                .mapToLong(Integer::longValue)
                .sum();
        Map<String, Object> summary = new HashMap<>();
        summary.put("adminCount", adminAccountMapper.selectCount(null));
        summary.put("departmentCount", departmentMapper.selectCount(null));
        summary.put("doctorCount", doctorMapper.selectCount(null));
        summary.put("nurseCount", nurseMapper.selectCount(null));
        summary.put("patientCount", patientMapper.selectCount(null));
        summary.put("drugCount", drugMapper.selectCount(null));
        summary.put("wardCount", wardMapper.selectCount(null));
        summary.put("pharmacyCount", pharmacyMapper.selectCount(null));
        summary.put("appointmentCount", appointmentMapper.selectCount(null));
        summary.put("pendingAppointmentCount", appointmentMapper.selectCount(new QueryWrapper<Appointment>().eq("status", "待就诊")));
        summary.put("medicalRecordCount", medicalRecordMapper.selectCount(null));
        summary.put("medicationOrderCount", medicationOrderMapper.selectCount(null));
        summary.put("lowStockDrugCount", drugMapper.selectCount(new QueryWrapper<Drug>().le("stock", 80)));
        summary.put("availableBedCount", availableBeds);
        return ActionResult.ok("ok", Map.of("summary", summary));
    }

    @GetMapping("/departments")
    public ActionResult getDepartments(@RequestParam(required = false) String q, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Department> wrapper = new QueryWrapper<>();
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            wrapper.and(item -> item.like("name", keyword)
                    .or().like("location", keyword)
                    .or().like("contact", keyword));
        }
        return ActionResult.ok("ok", Map.of("departments", departmentMapper.selectList(wrapper)));
    }

    @GetMapping("/appointments")
    public ActionResult getAppointments(@RequestParam(required = false) String q,
                                        @RequestParam(required = false) String status,
                                        @RequestParam(required = false) Long departmentId,
                                        HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Appointment> wrapper = new QueryWrapper<>();
        if (!isBlank(status)) wrapper.eq("status", status);
        if (departmentId != null) wrapper.eq("department_id", departmentId);
        List<Appointment> appointments = appointmentMapper.selectList(wrapper);
        attachAppointmentInfo(appointments);
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            appointments = appointments.stream()
                    .filter(appointment -> containsKeyword(appointment.getPatientName(), keyword)
                            || containsKeyword(appointment.getDoctorName(), keyword)
                            || containsKeyword(appointment.getDepartmentName(), keyword)
                            || containsKeyword(appointment.getDepartmentLocation(), keyword))
                    .toList();
        }
        appointments = appointments.stream()
                .sorted(Comparator.comparing(Appointment::getAppointmentDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        return ActionResult.ok("ok", Map.of("appointments", appointments));
    }

    @PutMapping("/appointments/{id}/cancel")
    public ActionResult cancelAppointment(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Appointment appointment = appointmentMapper.selectById(id);
        if (appointment == null) return ActionResult.fail("预约不存在");
        if ("已完成".equals(appointment.getStatus()) || "已出院".equals(appointment.getStatus())) {
            return ActionResult.fail("该预约已产生后续业务，不能取消");
        }
        appointmentMapper.updateStatus(id, "已取消");
        return ActionResult.ok("预约已取消");
    }

    @PostMapping("/departments")
    public ActionResult createDepartment(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Department department = buildDepartment(body);
        if (isBlank(department.getName())) return ActionResult.fail("科室名称不能为空");
        if (departmentMapper.selectCount(new QueryWrapper<Department>().eq("name", department.getName())) > 0) {
            return ActionResult.fail("科室名称已存在");
        }
        departmentMapper.insert(department);
        return ActionResult.ok("科室已新增", Map.of("department", department));
    }

    @PutMapping("/departments/{id}")
    public ActionResult updateDepartment(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                         HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Department department = buildDepartment(body);
        department.setDepartmentId(id);
        if (!isBlank(department.getName())
                && departmentMapper.selectCount(new QueryWrapper<Department>()
                .eq("name", department.getName()).ne("department_id", id)) > 0) {
            return ActionResult.fail("科室名称已存在");
        }
        return mutationResult(departmentMapper.updateById(department), "科室已更新", "科室不存在或未变更");
    }

    @DeleteMapping("/departments/{id}")
    public ActionResult deleteDepartment(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        if (doctorMapper.selectCount(new QueryWrapper<Doctor>().eq("department_id", id)) > 0) {
            return ActionResult.fail("该科室下仍有医生，不能删除");
        }
        if (nurseMapper.selectCount(new QueryWrapper<Nurse>().eq("department_id", id)) > 0) {
            return ActionResult.fail("该科室下仍有护士，不能删除");
        }
        return deleteResult(() -> departmentMapper.deleteById(id), "科室已删除");
    }

    @GetMapping("/doctors")
    public ActionResult getDoctors(@RequestParam(required = false) String q,
                                   @RequestParam(required = false) Long departmentId,
                                   @RequestParam(required = false) String gender,
                                   @RequestParam(required = false) String loginStatus,
                                   HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Doctor> wrapper = new QueryWrapper<>();
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            wrapper.and(item -> item.like("name", keyword)
                    .or().like("contact", keyword)
                    .or().like("id_card", keyword));
        }
        if (departmentId != null) wrapper.eq("department_id", departmentId);
        if (!isBlank(gender)) wrapper.eq("gender", gender);
        List<Doctor> doctors = doctorMapper.selectList(wrapper);
        attachDepartmentNames(doctors);
        attachDoctorAccounts(doctors);
        attachDoctorNurses(doctors);
        String status = asString(loginStatus);
        if (!isBlank(status)) {
            doctors = doctors.stream()
                    .filter(doctor -> status.equals(doctor.getLoginStatus()))
                    .toList();
        }
        return ActionResult.ok("ok", Map.of("doctors", doctors));
    }

    @PostMapping("/doctors")
    @Transactional
    public ActionResult createDoctor(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Doctor doctor = buildDoctor(body);
        if (isBlank(doctor.getName())) return ActionResult.fail("医生姓名不能为空");
        ActionResult validation = validateDoctor(doctor, null);
        if (validation != null) return validation;
        List<Long> nurseIds = doctorNurseIds(body);
        ActionResult nurseValidation = validateDoctorNurseAssignment(doctor, nurseIds);
        if (nurseValidation != null) return nurseValidation;
        doctorMapper.insert(doctor);

        DoctorAccount account = new DoctorAccount();
        account.setDoctorId(doctor.getDoctorId());
        account.setUsername(doctorUsername(body, doctor.getDoctorId()));
        account.setPassword(accountPassword(body));
        account.setLoginStatus("未登录");
        if (!isDoctorUsername(account.getUsername())) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("医生账号必须为dc开头的8位账号，例如dc000001");
        }
        if (doctorAccountMapper.selectCount(new QueryWrapper<DoctorAccount>().eq("username", account.getUsername())) > 0) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("医生登录账号已存在");
        }
        doctorAccountMapper.insert(account);
        syncDoctorNurses(doctor.getDoctorId(), nurseIds);
        return ActionResult.ok("医生已新增", Map.of("doctor", doctor, "account", account));
    }

    @PutMapping("/doctors/{id}")
    @Transactional
    public ActionResult updateDoctor(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                     HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Doctor doctor = buildDoctor(body);
        doctor.setDoctorId(id);
        ActionResult validation = validateDoctor(doctor, id);
        if (validation != null) return validation;
        List<Long> nurseIds = doctorNurseIds(body);
        ActionResult nurseValidation = validateDoctorNurseAssignment(doctor, nurseIds);
        if (nurseValidation != null) return nurseValidation;
        int changed = doctorMapper.updateById(doctor);
        if (changed <= 0) return ActionResult.fail("医生不存在或未变更");
        syncDoctorNurses(id, nurseIds);
        return ActionResult.ok("医生已更新");
    }

    @PutMapping("/doctors/{id}/password")
    public ActionResult resetDoctorPassword(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                            HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        String password = accountPassword(body);
        int changed = doctorAccountMapper.update(null, new UpdateWrapper<DoctorAccount>()
                .eq("doctor_id", id)
                .set("password", password)
                .set("login_status", "未登录"));
        return changed > 0 ? ActionResult.ok("医生账号密码已重置") : ActionResult.fail("医生账号不存在");
    }

    @DeleteMapping("/doctors/{id}")
    @Transactional
    public ActionResult deleteDoctor(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        if (doctorHasBusinessData(id)) return ActionResult.fail("该医生已有预约、病历或处方订单，不能删除");
        doctorNurseRelationMapper.deleteByDoctorId(id);
        doctorAccountMapper.delete(new QueryWrapper<DoctorAccount>().eq("doctor_id", id));
        try {
            int changed = doctorMapper.deleteById(id);
            if (changed <= 0) {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return ActionResult.fail("医生不存在");
            }
            return ActionResult.ok("医生已删除");
        } catch (RuntimeException e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("删除医生失败");
        }
    }

    @GetMapping("/nurses")
    public ActionResult getNurses(@RequestParam(required = false) String q,
                                  @RequestParam(required = false) Long departmentId,
                                  @RequestParam(required = false) String gender,
                                  @RequestParam(required = false) String loginStatus,
                                  HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Nurse> wrapper = new QueryWrapper<>();
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            wrapper.and(item -> item.like("name", keyword)
                    .or().like("contact", keyword)
                    .or().like("id_card", keyword));
        }
        if (departmentId != null) wrapper.eq("department_id", departmentId);
        if (!isBlank(gender)) wrapper.eq("gender", gender);
        List<Nurse> nurses = nurseMapper.selectList(wrapper);
        attachNurseInfo(nurses);
        String status = asString(loginStatus);
        if (!isBlank(status)) {
            nurses = nurses.stream()
                    .filter(nurse -> status.equals(nurse.getLoginStatus()))
                    .toList();
        }
        return ActionResult.ok("ok", Map.of("nurses", nurses));
    }

    @PostMapping("/nurses")
    @Transactional
    public ActionResult createNurse(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Nurse nurse = buildNurse(body);
        if (isBlank(nurse.getName())) return ActionResult.fail("护士姓名不能为空");
        ActionResult validation = validateNurse(nurse, null);
        if (validation != null) return validation;
        List<Long> doctorIds = nurseDoctorIds(body);
        ActionResult doctorValidation = validateNurseDoctorAssignment(nurse, doctorIds);
        if (doctorValidation != null) return doctorValidation;
        nurseMapper.insert(nurse);

        NurseAccount account = new NurseAccount();
        account.setNurseId(nurse.getNurseId());
        account.setUsername(nurseUsername(body, nurse.getNurseId()));
        account.setPassword(accountPassword(body));
        account.setLoginStatus("未登录");
        if (!isNurseUsername(account.getUsername())) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("护士账号必须为nur开头的9位账号，例如nur000001");
        }
        if (nurseAccountMapper.selectCount(new QueryWrapper<NurseAccount>().eq("username", account.getUsername())) > 0) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("护士登录账号已存在");
        }
        nurseAccountMapper.insert(account);
        if (body.containsKey("doctorIds")) {
            syncNurseDoctors(nurse.getNurseId(), doctorIds);
        }
        return ActionResult.ok("护士已新增", Map.of("nurse", nurse, "account", account));
    }

    @PutMapping("/nurses/{id}")
    @Transactional
    public ActionResult updateNurse(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                    HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Nurse nurse = buildNurse(body);
        nurse.setNurseId(id);
        ActionResult validation = validateNurse(nurse, id);
        if (validation != null) return validation;
        List<Long> doctorIds = nurseDoctorIds(body);
        ActionResult doctorValidation = validateNurseDoctorAssignment(nurse, doctorIds);
        if (doctorValidation != null) return doctorValidation;
        if (nurseMapper.selectById(id) == null) return ActionResult.fail("护士不存在");
        nurseMapper.updateById(nurse);
        if (body.containsKey("doctorIds")) {
            syncNurseDoctors(id, doctorIds);
        }
        return ActionResult.ok("护士已更新");
    }

    @PutMapping("/nurses/{id}/password")
    public ActionResult resetNursePassword(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                           HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        String password = accountPassword(body);
        int changed = nurseAccountMapper.update(null, new UpdateWrapper<NurseAccount>()
                .eq("nurse_id", id)
                .set("password", password)
                .set("login_status", "未登录"));
        return changed > 0 ? ActionResult.ok("护士账号密码已重置") : ActionResult.fail("护士账号不存在");
    }

    @DeleteMapping("/nurses/{id}")
    @Transactional
    public ActionResult deleteNurse(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        if (nurseHasBusinessData(id)) return ActionResult.fail("该护士已有医生分配、签到、取药或护理记录，不能删除");
        nurseAccountMapper.delete(new QueryWrapper<NurseAccount>().eq("nurse_id", id));
        return deleteResult(() -> nurseMapper.deleteById(id), "护士已删除");
    }

    @GetMapping("/patients")
    public ActionResult getPatients(@RequestParam(required = false) String q,
                                    @RequestParam(required = false) String gender,
                                    @RequestParam(required = false) String loginStatus,
                                    HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Patient> wrapper = new QueryWrapper<>();
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            wrapper.and(item -> item.like("name", keyword)
                    .or().like("contact", keyword)
                    .or().like("id_card", keyword));
        }
        if (!isBlank(gender)) wrapper.eq("gender", gender);
        List<Patient> patients = patientMapper.selectList(wrapper);
        attachPatientAccounts(patients);
        String status = asString(loginStatus);
        if (!isBlank(status)) {
            patients = patients.stream()
                    .filter(patient -> status.equals(patient.getLoginStatus()))
                    .toList();
        }
        return ActionResult.ok("ok", Map.of("patients", patients));
    }

    @PostMapping("/patients")
    @Transactional
    public ActionResult createPatient(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Patient patient = buildPatient(body);
        if (isBlank(patient.getName())) return ActionResult.fail("患者姓名不能为空");
        ActionResult validation = validatePatient(patient, null);
        if (validation != null) return validation;
        patientMapper.insert(patient);

        PatientAccount account = new PatientAccount();
        account.setPatientId(patient.getPatientId());
        account.setUsername(patientUsername(body, patient.getPatientId()));
        account.setPassword(accountPassword(body));
        account.setLoginStatus("未登录");
        if (!isPatientUsername(account.getUsername())) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("患者账号必须为p开头的7位账号，例如p000001");
        }
        if (patientAccountMapper.selectCount(new QueryWrapper<PatientAccount>().eq("username", account.getUsername())) > 0) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("患者登录账号已存在");
        }
        patientAccountMapper.insert(account);
        return ActionResult.ok("患者已新增", Map.of("patient", patient, "account", account));
    }

    @PutMapping("/patients/{id}")
    public ActionResult updatePatient(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                      HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Patient patient = buildPatient(body);
        patient.setPatientId(id);
        ActionResult validation = validatePatient(patient, id);
        if (validation != null) return validation;
        return mutationResult(patientMapper.updateById(patient), "患者已更新", "患者不存在或未变更");
    }

    @PutMapping("/patients/{id}/password")
    public ActionResult resetPatientPassword(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                             HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        String password = accountPassword(body);
        int changed = patientAccountMapper.update(null, new UpdateWrapper<PatientAccount>()
                .eq("patient_id", id)
                .set("password", password)
                .set("login_status", "未登录"));
        return changed > 0 ? ActionResult.ok("患者账号密码已重置") : ActionResult.fail("患者账号不存在");
    }

    @DeleteMapping("/patients/{id}")
    @Transactional
    public ActionResult deletePatient(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        if (patientHasBusinessData(id)) return ActionResult.fail("该患者已有预约、住院、病历或订单，不能删除");
        patientAccountMapper.delete(new QueryWrapper<PatientAccount>().eq("patient_id", id));
        try {
            int changed = patientMapper.deleteById(id);
            if (changed <= 0) {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return ActionResult.fail("患者不存在");
            }
            return ActionResult.ok("患者已删除");
        } catch (RuntimeException e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return ActionResult.fail("删除患者失败");
        }
    }

    @GetMapping("/drugs")
    public ActionResult getDrugs(@RequestParam(required = false) String q,
                                 @RequestParam(required = false) Boolean lowStock,
                                 HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Drug> wrapper = new QueryWrapper<>();
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            wrapper.and(item -> item.like("name", keyword)
                    .or().like("specification", keyword));
        }
        if (Boolean.TRUE.equals(lowStock)) wrapper.le("stock", 80);
        return ActionResult.ok("ok", Map.of("drugs", drugMapper.selectList(wrapper)));
    }

    @PostMapping("/drugs")
    public ActionResult createDrug(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Drug drug = buildDrug(body);
        if (isBlank(drug.getName())) return ActionResult.fail("药品名称不能为空");
        ActionResult validation = validateDrug(drug);
        if (validation != null) return validation;
        drugMapper.insert(drug);
        return ActionResult.ok("药品已新增", Map.of("drug", drug));
    }

    @PutMapping("/drugs/{id}")
    public ActionResult updateDrug(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                   HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Drug drug = buildDrug(body);
        drug.setMedicationId(id);
        ActionResult validation = validateDrug(drug);
        if (validation != null) return validation;
        return mutationResult(drugMapper.updateById(drug), "药品已更新", "药品不存在或未变更");
    }

    @DeleteMapping("/drugs/{id}")
    public ActionResult deleteDrug(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        if (orderDetailMapper.selectCount(new QueryWrapper<OrderDetail>().eq("medication_id", id)) > 0) {
            return ActionResult.fail("该药品已有处方明细，不能删除");
        }
        return deleteResult(() -> drugMapper.deleteById(id), "药品已删除");
    }

    @GetMapping("/wards")
    public ActionResult getWards(@RequestParam(required = false) String q,
                                 @RequestParam(required = false) Boolean availableOnly,
                                 HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Ward> wrapper = new QueryWrapper<>();
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            wrapper.and(item -> item.like("type", keyword)
                    .or().like("location", keyword));
        }
        if (Boolean.TRUE.equals(availableOnly)) wrapper.gt("available_beds", 0);
        return ActionResult.ok("ok", Map.of("wards", wardMapper.selectList(wrapper)));
    }

    @PostMapping("/wards")
    public ActionResult createWard(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Ward ward = buildWard(body);
        if (isBlank(ward.getType())) return ActionResult.fail("病房类型不能为空");
        ActionResult validation = validateWard(ward);
        if (validation != null) return validation;
        wardMapper.insert(ward);
        return ActionResult.ok("病房已新增", Map.of("ward", ward));
    }

    @PutMapping("/wards/{id}")
    public ActionResult updateWard(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                   HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Ward ward = buildWard(body);
        ward.setWardId(id);
        ActionResult validation = validateWard(ward);
        if (validation != null) return validation;
        return mutationResult(wardMapper.updateById(ward), "病房已更新", "病房不存在或未变更");
    }

    @DeleteMapping("/wards/{id}")
    public ActionResult deleteWard(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        if (admissionRecordMapper.selectCount(new QueryWrapper<AdmissionRecord>().eq("ward_id", id)) > 0) {
            return ActionResult.fail("该病房已有住院记录，不能删除");
        }
        return deleteResult(() -> wardMapper.deleteById(id), "病房已删除");
    }

    @GetMapping("/pharmacies")
    public ActionResult getPharmacies(@RequestParam(required = false) String q, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        QueryWrapper<Pharmacy> wrapper = new QueryWrapper<>();
        String keyword = asString(q);
        if (!isBlank(keyword)) {
            wrapper.and(item -> item.like("name", keyword)
                    .or().like("location", keyword)
                    .or().like("contact", keyword));
        }
        return ActionResult.ok("ok", Map.of("pharmacies", pharmacyMapper.selectList(wrapper)));
    }

    @PostMapping("/pharmacies")
    public ActionResult createPharmacy(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Pharmacy pharmacy = buildPharmacy(body);
        if (isBlank(pharmacy.getName())) return ActionResult.fail("药房名称不能为空");
        pharmacyMapper.insert(pharmacy);
        return ActionResult.ok("药房已新增", Map.of("pharmacy", pharmacy));
    }

    @PutMapping("/pharmacies/{id}")
    public ActionResult updatePharmacy(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                       HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Pharmacy pharmacy = buildPharmacy(body);
        pharmacy.setPharmacyId(id);
        return mutationResult(pharmacyMapper.updateById(pharmacy), "药房已更新", "药房不存在或未变更");
    }

    @DeleteMapping("/pharmacies/{id}")
    public ActionResult deletePharmacy(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        if (medicationOrderMapper.selectCount(new QueryWrapper<MedicationOrder>().eq("pharmacy_id", id)) > 0) {
            return ActionResult.fail("该药房已有药品订单，不能删除");
        }
        return deleteResult(() -> pharmacyMapper.deleteById(id), "药房已删除");
    }

    private ActionResult requireAdmin(HttpSession session) {
        return session.getAttribute("adminUserId") != null ? null : ActionResult.fail("无管理员权限");
    }

    private Department buildDepartment(Map<String, Object> body) {
        Department department = new Department();
        department.setName(asString(body.get("name")));
        department.setLocation(asString(body.get("location")));
        department.setContact(asString(body.get("contact")));
        return department;
    }

    private Doctor buildDoctor(Map<String, Object> body) {
        Doctor doctor = new Doctor();
        doctor.setDepartmentId(asLong(body.get("departmentId")));
        doctor.setName(asString(body.get("name")));
        doctor.setAge(asInteger(body.get("age")));
        doctor.setGender(asString(body.get("gender")));
        doctor.setContact(asString(body.get("contact")));
        doctor.setIdCard(asString(body.get("idCard")));
        return doctor;
    }

    private Nurse buildNurse(Map<String, Object> body) {
        Nurse nurse = new Nurse();
        nurse.setDepartmentId(asLong(body.get("departmentId")));
        nurse.setName(asString(body.get("name")));
        nurse.setAge(asInteger(body.get("age")));
        nurse.setGender(asString(body.get("gender")));
        nurse.setContact(asString(body.get("contact")));
        nurse.setIdCard(asString(body.get("idCard")));
        return nurse;
    }

    private Patient buildPatient(Map<String, Object> body) {
        Patient patient = new Patient();
        patient.setName(asString(body.get("name")));
        patient.setAge(asInteger(body.get("age")));
        patient.setGender(asString(body.get("gender")));
        patient.setContact(asString(body.get("contact")));
        patient.setIdCard(asString(body.get("idCard")));
        return patient;
    }

    private Drug buildDrug(Map<String, Object> body) {
        Drug drug = new Drug();
        drug.setName(asString(body.get("name")));
        drug.setPrice(asBigDecimal(body.get("price")));
        drug.setStock(asInteger(body.get("stock")));
        drug.setSpecification(asString(body.get("specification")));
        return drug;
    }

    private Ward buildWard(Map<String, Object> body) {
        Ward ward = new Ward();
        ward.setType(asString(body.get("type")));
        ward.setLocation(asString(body.get("location")));
        ward.setTotalCapacity(asInteger(body.get("totalCapacity")));
        ward.setAvailableBeds(asInteger(body.get("availableBeds")));
        ward.setCost(asBigDecimal(body.get("cost")));
        return ward;
    }

    private Pharmacy buildPharmacy(Map<String, Object> body) {
        Pharmacy pharmacy = new Pharmacy();
        pharmacy.setName(asString(body.get("name")));
        pharmacy.setLocation(asString(body.get("location")));
        pharmacy.setContact(asString(body.get("contact")));
        return pharmacy;
    }

    private void attachDepartmentNames(List<Doctor> doctors) {
        Map<Long, String> departmentNames = departmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(Department::getDepartmentId, Department::getName, (left, right) -> left));
        doctors.forEach(doctor -> doctor.setDepartmentName(departmentNames.get(doctor.getDepartmentId())));
    }

    private void attachAppointmentInfo(List<Appointment> appointments) {
        Map<Long, String> departmentNames = departmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(Department::getDepartmentId, Department::getName, (left, right) -> left));
        Map<Long, String> departmentLocations = departmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(Department::getDepartmentId, Department::getLocation, (left, right) -> left));
        appointments.forEach(appointment -> {
            Patient patient = patientMapper.selectById(appointment.getPatientId());
            Doctor doctor = doctorMapper.selectById(appointment.getDoctorId());
            appointment.setPatientName(patient == null ? null : patient.getName());
            appointment.setDoctorName(doctor == null ? null : doctor.getName());
            appointment.setDepartmentName(departmentNames.get(appointment.getDepartmentId()));
            appointment.setDepartmentLocation(departmentLocations.get(appointment.getDepartmentId()));
        });
    }

    private void attachDoctorAccounts(List<Doctor> doctors) {
        doctors.forEach(doctor -> {
            DoctorAccount account = doctorAccountMapper.getByDoctorId(doctor.getDoctorId());
            if (account != null) {
                doctor.setAccountId(account.getAccountId());
                doctor.setUsername(account.getUsername());
                doctor.setLoginStatus(account.getLoginStatus());
            }
        });
    }

    private void attachDoctorNurses(List<Doctor> doctors) {
        doctors.forEach(doctor -> {
            doctor.setNurseIds(doctorNurseRelationMapper.getNurseIdsByDoctorId(doctor.getDoctorId()));
            doctor.setNurseNames(doctorNurseRelationMapper.getNurseNamesByDoctorId(doctor.getDoctorId()));
        });
    }

    private void attachNurseInfo(List<Nurse> nurses) {
        Map<Long, String> departmentNames = departmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(Department::getDepartmentId, Department::getName, (left, right) -> left));
        nurses.forEach(nurse -> {
            nurse.setDepartmentName(departmentNames.get(nurse.getDepartmentId()));
            NurseAccount account = nurseAccountMapper.getByNurseId(nurse.getNurseId());
            if (account != null) {
                nurse.setAccountId(account.getAccountId());
                nurse.setUsername(account.getUsername());
                nurse.setLoginStatus(account.getLoginStatus());
            }
            nurse.setDoctorIds(doctorNurseRelationMapper.getDoctorIdsByNurseId(nurse.getNurseId()));
            nurse.setDoctorNames(doctorNurseRelationMapper.getDoctorNamesByNurseId(nurse.getNurseId()));
        });
    }

    private void attachPatientAccounts(List<Patient> patients) {
        patients.forEach(patient -> {
            PatientAccount account = patientAccountMapper.getByPatientId(patient.getPatientId());
            if (account != null) {
                patient.setAccountId(account.getAccountId());
                patient.setUsername(account.getUsername());
                patient.setLoginStatus(account.getLoginStatus());
            }
        });
    }

    private ActionResult validateDoctor(Doctor doctor, Long currentDoctorId) {
        if (isBlank(doctor.getIdCard())) {
            return ActionResult.fail("医生身份证号不能为空");
        }
        if (doctor.getDepartmentId() == null || departmentMapper.selectById(doctor.getDepartmentId()) == null) {
            return ActionResult.fail("请选择有效科室");
        }
        if (doctor.getAge() != null && (doctor.getAge() <= 0 || doctor.getAge() > 120)) {
            return ActionResult.fail("医生年龄必须在1到120之间");
        }
        if (!isBlank(doctor.getIdCard())) {
            QueryWrapper<Doctor> wrapper = new QueryWrapper<Doctor>().eq("id_card", doctor.getIdCard());
            if (currentDoctorId != null) wrapper.ne("doctor_id", currentDoctorId);
            if (doctorMapper.selectCount(wrapper) > 0) return ActionResult.fail("医生身份证号已存在");
        }
        return null;
    }

    private ActionResult validateNurse(Nurse nurse, Long currentNurseId) {
        if (isBlank(nurse.getName())) {
            return ActionResult.fail("护士姓名不能为空");
        }
        if (isBlank(nurse.getIdCard())) {
            return ActionResult.fail("护士身份证号不能为空");
        }
        if (nurse.getDepartmentId() == null || departmentMapper.selectById(nurse.getDepartmentId()) == null) {
            return ActionResult.fail("请选择有效科室");
        }
        if (nurse.getAge() != null && (nurse.getAge() <= 0 || nurse.getAge() > 120)) {
            return ActionResult.fail("护士年龄必须在1到120之间");
        }
        if (!isBlank(nurse.getIdCard())) {
            QueryWrapper<Nurse> wrapper = new QueryWrapper<Nurse>().eq("id_card", nurse.getIdCard());
            if (currentNurseId != null) wrapper.ne("nurse_id", currentNurseId);
            if (nurseMapper.selectCount(wrapper) > 0) return ActionResult.fail("护士身份证号已存在");
        }
        return null;
    }

    private ActionResult validateDoctorNurseAssignment(Doctor doctor, List<Long> nurseIds) {
        if (nurseIds.size() != 1) {
            return ActionResult.fail("每名医生必须且只能分配一名同科室负责护士");
        }
        for (Long nurseId : nurseIds) {
            Nurse nurse = nurseMapper.selectById(nurseId);
            if (nurse == null) return ActionResult.fail("所选护士不存在: " + nurseId);
            if (!nurse.getDepartmentId().equals(doctor.getDepartmentId())) {
                return ActionResult.fail("护士必须与医生属于同一科室: " + nurse.getName());
            }
        }
        return null;
    }

    private ActionResult validateNurseDoctorAssignment(Nurse nurse, List<Long> doctorIds) {
        for (Long doctorId : doctorIds) {
            Doctor doctor = doctorMapper.selectById(doctorId);
            if (doctor == null) return ActionResult.fail("所选医生不存在: " + doctorId);
            if (doctor.getDepartmentId() == null || !doctor.getDepartmentId().equals(nurse.getDepartmentId())) {
                return ActionResult.fail("医生必须与护士属于同一科室: " + doctor.getName());
            }
        }
        return null;
    }

    private List<Long> doctorNurseIds(Map<String, Object> body) {
        List<Long> nurseIds = asLongList(body.get("nurseIds"));
        if (!nurseIds.isEmpty()) return nurseIds;
        Long nurseId = asLong(body.get("nurseId"));
        return nurseId == null ? List.of() : List.of(nurseId);
    }

    private List<Long> nurseDoctorIds(Map<String, Object> body) {
        return asLongList(body.get("doctorIds"));
    }

    private ActionResult validatePatient(Patient patient, Long currentPatientId) {
        if (isBlank(patient.getIdCard())) {
            return ActionResult.fail("患者身份证号不能为空");
        }
        if (patient.getAge() != null && (patient.getAge() <= 0 || patient.getAge() > 150)) {
            return ActionResult.fail("患者年龄必须在1到150之间");
        }
        if (!isBlank(patient.getIdCard())) {
            QueryWrapper<Patient> wrapper = new QueryWrapper<Patient>().eq("id_card", patient.getIdCard());
            if (currentPatientId != null) wrapper.ne("patient_id", currentPatientId);
            if (patientMapper.selectCount(wrapper) > 0) return ActionResult.fail("患者身份证号已存在");
        }
        return null;
    }

    private ActionResult validateDrug(Drug drug) {
        if (drug.getPrice() != null && drug.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            return ActionResult.fail("药品单价不能小于0");
        }
        if (drug.getStock() != null && drug.getStock() < 0) {
            return ActionResult.fail("药品库存不能小于0");
        }
        return null;
    }

    private ActionResult validateWard(Ward ward) {
        if (ward.getTotalCapacity() != null && ward.getTotalCapacity() < 0) {
            return ActionResult.fail("床位总数不能小于0");
        }
        if (ward.getAvailableBeds() != null && ward.getAvailableBeds() < 0) {
            return ActionResult.fail("可用床位不能小于0");
        }
        if (ward.getTotalCapacity() != null && ward.getAvailableBeds() != null
                && ward.getAvailableBeds() > ward.getTotalCapacity()) {
            return ActionResult.fail("可用床位不能大于床位总数");
        }
        if (ward.getCost() != null && ward.getCost().compareTo(BigDecimal.ZERO) < 0) {
            return ActionResult.fail("床位费不能小于0");
        }
        return null;
    }

    private boolean doctorHasBusinessData(Long doctorId) {
        return appointmentMapper.selectCount(new QueryWrapper<Appointment>().eq("doctor_id", doctorId)) > 0
                || medicalRecordMapper.selectCount(new QueryWrapper<MedicalRecord>().eq("doctor_id", doctorId)) > 0
                || medicationOrderMapper.selectCount(new QueryWrapper<MedicationOrder>().eq("doctor_id", doctorId)) > 0;
    }

    private boolean patientHasBusinessData(Long patientId) {
        return appointmentMapper.selectCount(new QueryWrapper<Appointment>().eq("patient_id", patientId)) > 0
                || medicalRecordMapper.selectCount(new QueryWrapper<MedicalRecord>().eq("patient_id", patientId)) > 0
                || medicationOrderMapper.selectCount(new QueryWrapper<MedicationOrder>().eq("patient_id", patientId)) > 0
                || admissionRecordMapper.selectCount(new QueryWrapper<AdmissionRecord>().eq("patient_id", patientId)) > 0;
    }

    private boolean nurseHasBusinessData(Long nurseId) {
        return doctorNurseRelationMapper.selectCount(new QueryWrapper<DoctorNurseRelation>().eq("nurse_id", nurseId)) > 0
                || medicationOrderMapper.selectCount(new QueryWrapper<MedicationOrder>().eq("pickup_nurse_id", nurseId)) > 0
                || checkInRecordMapper.selectCount(new QueryWrapper<CheckInRecord>().eq("nurse_id", nurseId)) > 0
                || admissionNurseRelationMapper.selectCount(new QueryWrapper<AdmissionNurseRelation>().eq("nurse_id", nurseId)) > 0
                || nursingRecordMapper.selectCount(new QueryWrapper<NursingRecord>().eq("nurse_id", nurseId)) > 0;
    }

    private ActionResult mutationResult(int changed, String successMessage, String failMessage) {
        return changed > 0 ? ActionResult.ok(successMessage) : ActionResult.fail(failMessage);
    }

    private ActionResult deleteResult(Supplier<Integer> deleteAction, String successMessage) {
        try {
            int changed = deleteAction.get();
            return changed > 0 ? ActionResult.ok(successMessage) : ActionResult.fail("数据不存在");
        } catch (DataIntegrityViolationException e) {
            return ActionResult.fail("存在关联业务数据，不能删除");
        }
    }

    private String doctorUsername(Map<String, Object> body, Long id) {
        String username = asString(body.get("username"));
        return isBlank(username) ? formatDoctorUsername(id) : username;
    }

    private String patientUsername(Map<String, Object> body, Long id) {
        String username = asString(body.get("username"));
        return isBlank(username) ? formatPatientUsername(id) : username;
    }

    private String nurseUsername(Map<String, Object> body, Long id) {
        String username = asString(body.get("username"));
        return isBlank(username) ? formatNurseUsername(id) : username;
    }

    private String formatDoctorUsername(Long doctorId) {
        return "dc" + String.format("%06d", doctorId);
    }

    private String formatPatientUsername(Long patientId) {
        return "p" + String.format("%06d", patientId);
    }

    private String formatNurseUsername(Long nurseId) {
        return "nur" + String.format("%06d", nurseId);
    }

    private boolean isDoctorUsername(String username) {
        return username != null && username.matches("^dc\\d{6}$");
    }

    private boolean isPatientUsername(String username) {
        return username != null && username.matches("^p\\d{6}$");
    }

    private boolean isNurseUsername(String username) {
        return username != null && username.matches("^nur\\d{6}$");
    }

    private void syncDoctorNurses(Long doctorId, List<Long> nurseIds) {
        doctorNurseRelationMapper.deleteByDoctorId(doctorId);
        for (Long nurseId : nurseIds) {
            DoctorNurseRelation relation = new DoctorNurseRelation();
            relation.setDoctorId(doctorId);
            relation.setNurseId(nurseId);
            doctorNurseRelationMapper.insert(relation);
        }
    }

    private void syncNurseDoctors(Long nurseId, List<Long> doctorIds) {
        doctorNurseRelationMapper.deleteByNurseId(nurseId);
        for (Long doctorId : doctorIds) {
            doctorNurseRelationMapper.deleteByDoctorId(doctorId);
            DoctorNurseRelation relation = new DoctorNurseRelation();
            relation.setDoctorId(doctorId);
            relation.setNurseId(nurseId);
            doctorNurseRelationMapper.insert(relation);
        }
    }

    private String accountPassword(Map<String, Object> body) {
        String password = asString(body.get("password"));
        return isBlank(password) ? "123456" : password;
    }

    private String asString(Object value) {
        if (value == null) return null;
        String text = value.toString().trim();
        return text.isEmpty() ? null : text;
    }

    private Long asLong(Object value) {
        if (value == null || value.toString().trim().isEmpty()) return null;
        if (value instanceof Number number) return number.longValue();
        return Long.valueOf(value.toString().trim());
    }

    private List<Long> asLongList(Object value) {
        if (value == null) return List.of();
        if (value instanceof List<?> list) {
            return list.stream()
                    .map(this::asLong)
                    .filter(item -> item != null)
                    .distinct()
                    .toList();
        }
        String text = value.toString().trim();
        if (text.isEmpty()) return List.of();
        return java.util.Arrays.stream(text.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .map(Long::valueOf)
                .distinct()
                .toList();
    }

    private Integer asInteger(Object value) {
        if (value == null || value.toString().trim().isEmpty()) return null;
        if (value instanceof Number number) return number.intValue();
        return Integer.valueOf(value.toString().trim());
    }

    private BigDecimal asBigDecimal(Object value) {
        if (value == null || value.toString().trim().isEmpty()) return null;
        if (value instanceof BigDecimal decimal) return decimal;
        if (value instanceof Number number) return BigDecimal.valueOf(number.doubleValue());
        return new BigDecimal(value.toString().trim());
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private boolean containsKeyword(String value, String keyword) {
        return value != null && keyword != null && value.contains(keyword);
    }
}
