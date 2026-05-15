package com.emr.presentation.controller;

import com.emr.application.dto.*;
import com.emr.application.service.*;
import com.emr.domain.entity.*;
import com.emr.infrastructure.mapper.*;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/doctor")
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorTreatmentController treatmentController;
    private final DoctorMedicationOrderController medicationOrderController;
    private final DoctorInfoController infoController;
    private final DoctorMapper doctorMapper;
    private final AppointmentMapper appointmentMapper;
    private final MedicalRecordMapper medicalRecordMapper;
    private final MedicationOrderMapper medicationOrderMapper;
    private final OrderDetailMapper orderDetailMapper;
    private final WardMapper wardMapper;
    private final DrugMapper drugMapper;
    private final PharmacyMapper pharmacyMapper;

    private Long getDoctorId(HttpSession session) {
        return (Long) session.getAttribute("userId");
    }

    // === 图20 医生执行出院 ===
    @GetMapping("/inpatients")
    public ActionResult getInpatients(HttpSession session) {
        // QueryTargetInpatient
        Long doctorId = getDoctorId(session);
        List<Appointment> appointments = appointmentMapper.getAppointmentByDoctorIdAndDate(doctorId, null);
        List<AdmissionRecord> admissions = new ArrayList<>();
        for (Appointment a : appointments) {
            // Find active admissions for these patients
            List<AdmissionRecord> records = appointmentMapper.getAppointmentByPatientId(a.getPatientId())
                    .stream().map(appt -> {
                        AdmissionRecord r = new AdmissionRecord();
                        r.setPatientId(appt.getPatientId());
                        return r;
                    }).toList();
            admissions.addAll(records);
        }
        return ActionResult.ok("ok", Map.of("inpatients", admissions));
    }

    @PutMapping("/discharge")
    public ActionResult discharge(@RequestBody Map<String, Object> body, HttpSession session) {
        Long admissionId = Long.valueOf(body.get("admissionId").toString());
        Long wardId = Long.valueOf(body.get("wardId").toString());
        // 图20: ConveyInformation → UpdateAdmissionRecord → GetWardByAdmissionId → UpdateBedStatus
        treatmentController.updateAdmissionRecord(admissionId, LocalDateTime.now(), "已出院");
        treatmentController.updateBedStatus(wardId, true);
        return ActionResult.ok("出院操作成功");
    }

    // === 图27 医生病人诊断 ===
    @GetMapping("/appointments")
    public ActionResult getAppointments(@RequestParam(required = false) String date,
                                         HttpSession session) {
        Long doctorId = getDoctorId(session);
        List<Appointment> appointments;
        if (date != null && !date.isEmpty()) {
            appointments = appointmentMapper.getAppointmentByDoctorIdAndDate(doctorId, date);
        } else {
            appointments = appointmentMapper.getAppointmentByDoctorIdAndDate(doctorId,
                    java.time.LocalDate.now().toString());
        }
        return ActionResult.ok("ok", Map.of("appointments", appointments));
    }

    @PostMapping("/prescriptions")
    public ActionResult submitPrescription(@RequestBody Map<String, Object> body, HttpSession session) {
        // 图27: ShowPrescriptionWindow → ConveyInformation → createMedicalRecord → createAdmissionRecord
        Long doctorId = getDoctorId(session);
        Long patientId = Long.valueOf(body.get("patientId").toString());
        Long appointmentId = Long.valueOf(body.get("appointmentId").toString());
        String diagnosis = (String) body.get("diagnosis");
        String treatmentPlan = (String) body.get("treatmentPlan");
        String prescriptionContent = (String) body.get("prescriptionContent");
        boolean needAdmission = Boolean.TRUE.equals(body.get("needAdmission"));
        Long wardId = body.get("wardId") != null ? Long.valueOf(body.get("wardId").toString()) : null;
        String wardType = (String) body.get("wardType");

        return treatmentController.prescribeDrug(patientId, doctorId, appointmentId,
                diagnosis, treatmentPlan, prescriptionContent, needAdmission, wardId, wardType);
    }

    // === 图21 医生查看处方 ===
    @GetMapping("/prescriptions")
    public ActionResult getPrescriptions(@RequestParam(required = false) String patientName,
                                          HttpSession session) {
        Long doctorId = getDoctorId(session);
        // GetMedicalRecordByDoctorId or GetMedicalRecordByDoctorIdAndName
        List<MedicalRecord> records;
        if (patientName != null && !patientName.isEmpty()) {
            records = medicalRecordMapper.getRecordByDoctorIdAndName(doctorId, patientName);
        } else {
            records = medicalRecordMapper.getRecordByDoctorId(doctorId);
        }
        return ActionResult.ok("ok", Map.of("prescriptions", records));
    }

    @GetMapping("/prescriptions/{id}")
    public ActionResult getPrescriptionDetail(@PathVariable Long id, HttpSession session) {
        // 图21: GetMedicalRecordDetailById → ShowPrescriptionDetailWindow
        MedicalRecord record = medicalRecordMapper.getMedicalRecordDetailById(id);
        if (record == null) return ActionResult.fail("未找到处方信息");
        // Also get medications for this record
        return ActionResult.ok("ok", Map.of("prescription", record));
    }

    // === 图28 医生开药品订单 ===
    @PostMapping("/drug-orders")
    public ActionResult createDrugOrder(@RequestBody Map<String, Object> body, HttpSession session) {
        Long doctorId = getDoctorId(session);
        Long patientId = Long.valueOf(body.get("patientId").toString());
        Long pharmacyId = Long.valueOf(body.get("pharmacyId").toString());
        Long departmentId = body.get("departmentId") != null ?
                Long.valueOf(body.get("departmentId").toString()) : null;
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> drugItems = (List<Map<String, Object>>) body.get("drugItems");

        return treatmentController.createMedicationOrder(patientId, doctorId, pharmacyId,
                departmentId, drugItems);
    }

    // === 图22/29 医生查看/取消订单 ===
    @GetMapping("/drug-orders")
    public ActionResult getDrugOrders(@RequestParam(required = false) String patientName,
                                       @RequestParam(required = false) Long orderId,
                                       HttpSession session) {
        Long doctorId = getDoctorId(session);
        List<MedicationOrder> orders;
        if (patientName != null && !patientName.isEmpty()) {
            orders = medicationOrderController.getMedicationOrderByDoctorIdAndName(doctorId, patientName);
        } else if (orderId != null) {
            MedicationOrder order = medicationOrderController.getMedicationOrderDetailById(orderId);
            orders = order != null ? List.of(order) : List.of();
        } else {
            orders = medicationOrderController.queryMedicationOrderByDoctorId(doctorId);
        }
        return ActionResult.ok("ok", Map.of("orders", orders));
    }

    @GetMapping("/drug-orders/{id}")
    public ActionResult getDrugOrderDetail(@PathVariable Long id, HttpSession session) {
        MedicationOrder order = medicationOrderController.getMedicationOrderDetailById(id);
        if (order == null) return ActionResult.fail("未找到订单信息");
        List<OrderDetail> details = orderDetailMapper.getDetailByOrderId(id);
        return ActionResult.ok("ok", Map.of("order", order, "details", details));
    }

    @PutMapping("/drug-orders/{id}/cancel")
    public ActionResult cancelDrugOrder(@PathVariable Long id, HttpSession session) {
        Long doctorId = getDoctorId(session);
        return medicationOrderController.cancelMedicationOrder(id, doctorId);
    }

    // === 图31 医生个人信息 ===
    @GetMapping("/profile")
    public ActionResult getProfile(HttpSession session) {
        Long doctorId = getDoctorId(session);
        Doctor doctor = doctorMapper.getByDoctorId(doctorId);
        if (doctor == null) return ActionResult.fail("未找到医生信息");
        return ActionResult.ok("ok", Map.of("doctor", doctor));
    }

    @PutMapping("/profile")
    public ActionResult updateProfile(@RequestBody Map<String, String> body, HttpSession session) {
        Long doctorId = getDoctorId(session);
        String newContact = body.get("newContact");
        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");
        return infoController.updateUserInfo(doctorId, newContact, oldPassword, newPassword);
    }

    @DeleteMapping("/profile")
    public ActionResult deleteProfile(@RequestBody Map<String, String> body, HttpSession session) {
        Long doctorId = getDoctorId(session);
        String password = body.get("password");
        ActionResult result = infoController.deleteAccount(doctorId, password);
        if (result.isSuccess()) session.invalidate();
        return result;
    }

    // === 辅助数据 ===
    @GetMapping("/wards")
    public List<Ward> getAvailableWards() {
        return wardMapper.getAvailableWards();
    }

    @GetMapping("/drugs")
    public List<Drug> getDrugs() {
        return drugMapper.selectList(null);
    }

    @GetMapping("/pharmacies")
    public List<Pharmacy> getPharmacies() {
        return pharmacyMapper.selectList(null);
    }
}
