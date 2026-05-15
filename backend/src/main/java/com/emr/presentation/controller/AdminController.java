package com.emr.presentation.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.AdminAccount;
import com.emr.domain.entity.AdmissionRecord;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.Department;
import com.emr.domain.entity.Doctor;
import com.emr.domain.entity.DoctorAccount;
import com.emr.domain.entity.Drug;
import com.emr.domain.entity.MedicalRecord;
import com.emr.domain.entity.MedicationOrder;
import com.emr.domain.entity.OrderDetail;
import com.emr.domain.entity.Patient;
import com.emr.domain.entity.PatientAccount;
import com.emr.domain.entity.Pharmacy;
import com.emr.domain.entity.Ward;
import com.emr.infrastructure.mapper.AdminAccountMapper;
import com.emr.infrastructure.mapper.AdmissionRecordMapper;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.DepartmentMapper;
import com.emr.infrastructure.mapper.DoctorAccountMapper;
import com.emr.infrastructure.mapper.DoctorMapper;
import com.emr.infrastructure.mapper.DrugMapper;
import com.emr.infrastructure.mapper.MedicalRecordMapper;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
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
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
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
    private final PatientMapper patientMapper;
    private final PatientAccountMapper patientAccountMapper;
    private final DrugMapper drugMapper;
    private final WardMapper wardMapper;
    private final PharmacyMapper pharmacyMapper;
    private final AppointmentMapper appointmentMapper;
    private final MedicalRecordMapper medicalRecordMapper;
    private final MedicationOrderMapper medicationOrderMapper;
    private final AdmissionRecordMapper admissionRecordMapper;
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
    public ActionResult getDepartments(HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        return ActionResult.ok("ok", Map.of("departments", departmentMapper.selectList(null)));
    }

    @PostMapping("/departments")
    public ActionResult createDepartment(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Department department = buildDepartment(body);
        if (isBlank(department.getName())) return ActionResult.fail("科室名称不能为空");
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
        return mutationResult(departmentMapper.updateById(department), "科室已更新", "科室不存在或未变更");
    }

    @DeleteMapping("/departments/{id}")
    public ActionResult deleteDepartment(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        if (doctorMapper.selectCount(new QueryWrapper<Doctor>().eq("department_id", id)) > 0) {
            return ActionResult.fail("该科室下仍有医生，不能删除");
        }
        return deleteResult(() -> departmentMapper.deleteById(id), "科室已删除");
    }

    @GetMapping("/doctors")
    public ActionResult getDoctors(HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        List<Doctor> doctors = doctorMapper.selectList(null);
        attachDepartmentNames(doctors);
        return ActionResult.ok("ok", Map.of("doctors", doctors));
    }

    @PostMapping("/doctors")
    @Transactional
    public ActionResult createDoctor(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Doctor doctor = buildDoctor(body);
        if (isBlank(doctor.getName())) return ActionResult.fail("医生姓名不能为空");
        doctorMapper.insert(doctor);

        DoctorAccount account = new DoctorAccount();
        account.setDoctorId(doctor.getDoctorId());
        account.setUsername(accountUsername(body, doctor.getDoctorId()));
        account.setPassword(accountPassword(body));
        account.setLoginStatus("未登录");
        doctorAccountMapper.insert(account);
        return ActionResult.ok("医生已新增", Map.of("doctor", doctor, "account", account));
    }

    @PutMapping("/doctors/{id}")
    public ActionResult updateDoctor(@PathVariable Long id, @RequestBody Map<String, Object> body,
                                     HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Doctor doctor = buildDoctor(body);
        doctor.setDoctorId(id);
        return mutationResult(doctorMapper.updateById(doctor), "医生已更新", "医生不存在或未变更");
    }

    @DeleteMapping("/doctors/{id}")
    @Transactional
    public ActionResult deleteDoctor(@PathVariable Long id, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        if (doctorHasBusinessData(id)) return ActionResult.fail("该医生已有预约、病历或处方订单，不能删除");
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

    @GetMapping("/patients")
    public ActionResult getPatients(HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        return ActionResult.ok("ok", Map.of("patients", patientMapper.selectList(null)));
    }

    @PostMapping("/patients")
    @Transactional
    public ActionResult createPatient(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Patient patient = buildPatient(body);
        if (isBlank(patient.getName())) return ActionResult.fail("患者姓名不能为空");
        patientMapper.insert(patient);

        PatientAccount account = new PatientAccount();
        account.setPatientId(patient.getPatientId());
        account.setUsername(accountUsername(body, patient.getPatientId()));
        account.setPassword(accountPassword(body));
        account.setLoginStatus("未登录");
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
        return mutationResult(patientMapper.updateById(patient), "患者已更新", "患者不存在或未变更");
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
    public ActionResult getDrugs(HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        return ActionResult.ok("ok", Map.of("drugs", drugMapper.selectList(null)));
    }

    @PostMapping("/drugs")
    public ActionResult createDrug(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Drug drug = buildDrug(body);
        if (isBlank(drug.getName())) return ActionResult.fail("药品名称不能为空");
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
    public ActionResult getWards(HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        return ActionResult.ok("ok", Map.of("wards", wardMapper.selectList(null)));
    }

    @PostMapping("/wards")
    public ActionResult createWard(@RequestBody Map<String, Object> body, HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        Ward ward = buildWard(body);
        if (isBlank(ward.getType())) return ActionResult.fail("病房类型不能为空");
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
    public ActionResult getPharmacies(HttpSession session) {
        ActionResult denied = requireAdmin(session);
        if (denied != null) return denied;
        return ActionResult.ok("ok", Map.of("pharmacies", pharmacyMapper.selectList(null)));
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
        return "admin".equals(session.getAttribute("role")) ? null : ActionResult.fail("无管理员权限");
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

    private String accountUsername(Map<String, Object> body, Long id) {
        String username = asString(body.get("username"));
        return isBlank(username) ? String.valueOf(id) : username;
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
}
