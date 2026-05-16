package com.emr.presentation.controller;

import com.emr.application.dto.ActionResult;
import com.emr.application.service.DoctorInfoController;
import com.emr.application.service.DoctorMedicationOrderController;
import com.emr.application.service.DoctorTreatmentController;
import com.emr.domain.entity.AdmissionRecord;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.Doctor;
import com.emr.domain.entity.Drug;
import com.emr.domain.entity.MedicalRecord;
import com.emr.domain.entity.MedicationOrder;
import com.emr.domain.entity.NursingRecord;
import com.emr.domain.entity.OrderDetail;
import com.emr.domain.entity.Pharmacy;
import com.emr.domain.entity.Ward;
import com.emr.infrastructure.mapper.AdmissionNurseRelationMapper;
import com.emr.infrastructure.mapper.AdmissionRecordMapper;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.DoctorMapper;
import com.emr.infrastructure.mapper.DoctorNurseRelationMapper;
import com.emr.infrastructure.mapper.DrugMapper;
import com.emr.infrastructure.mapper.MedicalRecordMapper;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
import com.emr.infrastructure.mapper.NursingRecordMapper;
import com.emr.infrastructure.mapper.OrderDetailMapper;
import com.emr.infrastructure.mapper.PharmacyMapper;
import com.emr.infrastructure.mapper.WardMapper;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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
    private final AdmissionRecordMapper admissionRecordMapper;
    private final AdmissionNurseRelationMapper admissionNurseRelationMapper;
    private final DoctorNurseRelationMapper doctorNurseRelationMapper;
    private final NursingRecordMapper nursingRecordMapper;

    private Long getDoctorId(HttpSession session) {
        Long doctorId = (Long) session.getAttribute("doctorUserId");
        if (doctorId != null) return doctorId;
        return "doctor".equals(session.getAttribute("role")) ? (Long) session.getAttribute("userId") : null;
    }

    @GetMapping("/inpatients")
    public ActionResult getInpatients(HttpSession session) {
        Long doctorId = getDoctorId(session);
        List<AdmissionRecord> admissions = admissionRecordMapper.getActiveAdmissionsByDoctorId(doctorId);
        return ActionResult.ok("ok", Map.of("inpatients", admissions));
    }

    @PutMapping("/discharge")
    public ActionResult discharge(@RequestBody Map<String, Object> body, HttpSession session) {
        Long doctorId = getDoctorId(session);
        Long admissionId = parseLong(body.get("admissionId"));
        Long appointmentId = parseLong(body.get("appointmentId"));
        Long patientId = parseLong(body.get("patientId"));

        AdmissionRecord admission = null;
        if (admissionId != null) {
            admission = admissionRecordMapper.getAdmissionDetailById(admissionId);
        } else {
            List<AdmissionRecord> activeAdmissions = admissionRecordMapper.getActiveAdmissionsByDoctorId(doctorId);
            for (AdmissionRecord candidate : activeAdmissions) {
                boolean sameAppointment = appointmentId != null && Objects.equals(candidate.getAppointmentId(), appointmentId);
                boolean samePatient = patientId != null && Objects.equals(candidate.getPatientId(), patientId);
                if (sameAppointment || samePatient) {
                    admission = candidate;
                    break;
                }
            }
        }

        if (admission == null) return ActionResult.fail("未找到住院记录");
        if (admission.getDischargeDate() != null || "已出院".equals(admission.getStatus())) {
            return ActionResult.fail("该患者已出院");
        }
        LocalDateTime dischargeDate = LocalDateTime.now();
        BigDecimal drugTotal = medicationOrderMapper.sumMedicationCostByPatientBetween(
                admission.getPatientId(), admission.getAdmissionDate(), dischargeDate);
        Ward ward = wardMapper.selectById(admission.getWardId());
        BigDecimal wardCost = ward != null && ward.getCost() != null ? ward.getCost() : BigDecimal.ZERO;
        long days = admission.getAdmissionDate() == null
                ? 1
                : Math.max(1, ChronoUnit.DAYS.between(admission.getAdmissionDate().toLocalDate(), dischargeDate.toLocalDate()));
        BigDecimal stayTotal = wardCost.multiply(BigDecimal.valueOf(days));
        BigDecimal totalFee = drugTotal.add(stayTotal);

        treatmentController.updateAdmissionRecord(admission.getAdmissionId(), dischargeDate, "已出院");
        treatmentController.updateBedStatus(admission.getWardId(), true);
        admissionNurseRelationMapper.updateStatusByAdmissionId(admission.getAdmissionId(), "已结束");
        medicalRecordMapper.updateStatusByAdmissionId(admission.getAdmissionId(), "已出院", dischargeDate);
        if (admission.getAppointmentId() != null) {
            appointmentMapper.updateStatus(admission.getAppointmentId(), "已出院");
        } else if (appointmentId != null) {
            appointmentMapper.updateStatus(appointmentId, "已出院");
        }
        String message = "出院操作成功，总费用 " + totalFee + "，药品费用 " + drugTotal + "，住院费用 " + stayTotal;
        return ActionResult.ok(message, Map.of(
                "totalFee", totalFee,
                "drugTotal", drugTotal,
                "stayTotal", stayTotal,
                "stayDays", days
        ));
    }

    @GetMapping("/appointments")
    public ActionResult getAppointments(@RequestParam(required = false) String date,
                                         HttpSession session) {
        Long doctorId = getDoctorId(session);
        if (doctorId == null) return ActionResult.fail("无医生权限");
        String queryDate = date != null && !date.isBlank() ? date : LocalDate.now().toString();
        List<Appointment> appointments = appointmentMapper.getAppointmentByDoctorIdAndDate(doctorId, queryDate);
        return ActionResult.ok("ok", Map.of("appointments", appointments));
    }

    @PutMapping("/appointments/{id}/complete")
    public ActionResult completeConsultation(@PathVariable Long id, HttpSession session) {
        Long doctorId = getDoctorId(session);
        Appointment appointment = appointmentMapper.selectById(id);
        if (appointment == null) return ActionResult.fail("预约不存在");
        if (!Objects.equals(appointment.getDoctorId(), doctorId)) return ActionResult.fail("无权操作该预约");
        if ("已完成".equals(appointment.getStatus())) return ActionResult.fail("该预约已完成，不能重复完成就诊");
        if (!"就诊中".equals(appointment.getStatus())) return ActionResult.fail("只有就诊中的预约可以完成就诊");
        MedicalRecord record = medicalRecordMapper.getRecordByAppointmentId(id);
        if (record == null) {
            return ActionResult.fail("请先写处方或诊疗记录，再完成就诊");
        }
        record.setStatus("已完成");
        record.setEndAt(LocalDateTime.now());
        medicalRecordMapper.updateById(record);
        appointmentMapper.updateStatus(id, "已完成");
        return ActionResult.ok("就诊已完成");
    }

    @PostMapping("/prescriptions")
    public ActionResult submitPrescription(@RequestBody Map<String, Object> body, HttpSession session) {
        Long doctorId = getDoctorId(session);
        Long patientId = parseLong(body.get("patientId"));
        Long appointmentId = parseLong(body.get("appointmentId"));
        String diagnosis = asString(body.get("diagnosis"));
        String treatmentPlan = asString(body.get("treatmentPlan"));
        String prescriptionContent = asString(body.get("prescriptionContent"));
        boolean needAdmission = parseBoolean(body.get("needAdmission"));
        Long wardId = parseLong(body.get("wardId"));
        String wardType = asString(body.get("wardType"));

        return treatmentController.prescribeDrug(patientId, doctorId, appointmentId,
                diagnosis, treatmentPlan, prescriptionContent, needAdmission, wardId, wardType);
    }

    @GetMapping("/prescriptions")
    public ActionResult getPrescriptions(@RequestParam(required = false) String patientName,
                                          @RequestParam(required = false) String date,
                                           HttpSession session) {
        Long doctorId = getDoctorId(session);
        List<MedicalRecord> records = (patientName != null && !patientName.isEmpty())
                ? medicalRecordMapper.getRecordByDoctorIdAndName(doctorId, patientName)
                : medicalRecordMapper.getRecordByDoctorId(doctorId);
        LocalDate queryDate = parseOptionalDate(date);
        if (!isBlank(date) && queryDate == null) return ActionResult.fail("日期格式错误");
        if (queryDate != null) {
            records = records.stream()
                    .filter(record -> isSameDate(record.getRecordDate(), queryDate))
                    .toList();
        }
        return ActionResult.ok("ok", Map.of("prescriptions", records));
    }

    @GetMapping("/prescriptions/{id}")
    public ActionResult getPrescriptionDetail(@PathVariable Long id, HttpSession session) {
        Long doctorId = getDoctorId(session);
        MedicalRecord record = medicalRecordMapper.getMedicalRecordDetailById(id);
        if (record == null || !Objects.equals(record.getDoctorId(), doctorId)) return ActionResult.fail("未找到处方信息");
        List<String> medications = orderDetailMapper.getMedicationNamesByMedicalRecordId(id);
        List<MedicationOrder> orders = medicationOrderMapper.getOrdersByMedicalRecordId(id);
        Map<Long, List<OrderDetail>> orderDetails = new HashMap<>();
        for (MedicationOrder order : orders) {
            orderDetails.put(order.getOrderId(), orderDetailMapper.getDetailByOrderId(order.getOrderId()));
        }
        AdmissionRecord admission = record.getAdmissionId() == null
                ? null
                : admissionRecordMapper.getAdmissionDetailById(record.getAdmissionId());
        List<NursingRecord> nursingRecords = record.getAdmissionId() == null
                ? List.of()
                : nursingRecordMapper.getByAdmissionId(record.getAdmissionId());
        Map<String, Object> payload = new HashMap<>();
        payload.put("prescription", record);
        payload.put("medications", medications);
        payload.put("orders", orders);
        payload.put("orderDetails", orderDetails);
        payload.put("nursingRecords", nursingRecords);
        if (admission != null) payload.put("admission", admission);
        return ActionResult.ok("ok", payload);
    }

    @PostMapping("/drug-orders")
    public ActionResult createDrugOrder(@RequestBody Map<String, Object> body, HttpSession session) {
        Long doctorId = getDoctorId(session);
        Long patientId = parseLong(body.get("patientId"));
        Long pharmacyId = parseLong(body.get("pharmacyId"));
        Long departmentId = parseLong(body.get("departmentId"));
        Long appointmentId = parseLong(body.get("appointmentId"));
        Long medicalRecordId = parseLong(body.get("medicalRecordId"));
        String diagnosis = asString(body.get("diagnosis"));
        String treatmentPlan = asString(body.get("treatmentPlan"));
        String prescriptionContent = asString(body.get("prescriptionContent"));
        String advice = asString(body.get("advice"));
        String medicationInstruction = asString(body.get("medicationInstruction"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> drugItems = (List<Map<String, Object>>) body.get("drugItems");

        return treatmentController.createMedicationOrder(patientId, doctorId, pharmacyId,
                departmentId, appointmentId, medicalRecordId, diagnosis,
                firstNonBlank(advice, treatmentPlan),
                firstNonBlank(medicationInstruction, prescriptionContent),
                drugItems);
    }

    @GetMapping("/drug-orders")
    public ActionResult getDrugOrders(@RequestParam(required = false) String patientName,
                                       @RequestParam(required = false) Long orderId,
                                       @RequestParam(required = false) String date,
                                        HttpSession session) {
        Long doctorId = getDoctorId(session);
        List<MedicationOrder> orders;
        if (patientName != null && !patientName.isEmpty()) {
            orders = medicationOrderController.getMedicationOrderByDoctorIdAndName(doctorId, patientName);
        } else if (orderId != null) {
            MedicationOrder order = medicationOrderController.getMedicationOrderDetailById(orderId);
            orders = order != null && Objects.equals(order.getDoctorId(), doctorId) ? List.of(order) : List.of();
        } else {
            orders = medicationOrderController.queryMedicationOrderByDoctorId(doctorId);
        }
        LocalDate queryDate = parseOptionalDate(date);
        if (!isBlank(date) && queryDate == null) return ActionResult.fail("日期格式错误");
        if (queryDate != null) {
            orders = orders.stream()
                    .filter(order -> isSameDate(order.getOrderDate(), queryDate))
                    .toList();
        }
        return ActionResult.ok("ok", Map.of("orders", orders));
    }

    @GetMapping("/drug-orders/{id}")
    public ActionResult getDrugOrderDetail(@PathVariable Long id, HttpSession session) {
        Long doctorId = getDoctorId(session);
        MedicationOrder order = medicationOrderController.getMedicationOrderDetailById(id);
        if (order == null || !Objects.equals(order.getDoctorId(), doctorId)) return ActionResult.fail("未找到订单信息");
        List<OrderDetail> details = orderDetailMapper.getDetailByOrderId(id);
        return ActionResult.ok("ok", Map.of("order", order, "details", details));
    }

    @PutMapping("/drug-orders/{id}/cancel")
    public ActionResult cancelDrugOrder(@PathVariable Long id, HttpSession session) {
        Long doctorId = getDoctorId(session);
        return medicationOrderController.cancelMedicationOrder(id, doctorId);
    }

    @GetMapping("/profile")
    public ActionResult getProfile(HttpSession session) {
        Long doctorId = getDoctorId(session);
        if (doctorId == null) return ActionResult.fail("无医生权限");
        Doctor doctor = doctorMapper.getByDoctorId(doctorId);
        if (doctor == null) return ActionResult.fail("未找到医生信息");
        doctor.setNurseIds(doctorNurseRelationMapper.getNurseIdsByDoctorId(doctorId));
        doctor.setNurseNames(doctorNurseRelationMapper.getNurseNamesByDoctorId(doctorId));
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

    private Long parseLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.longValue();
        String text = value.toString().trim();
        return text.isEmpty() ? null : Long.valueOf(text);
    }

    private boolean parseBoolean(Object value) {
        if (value == null) return false;
        if (value instanceof Boolean bool) return bool;
        return Boolean.parseBoolean(value.toString());
    }

    private String asString(Object value) {
        return value == null ? null : value.toString();
    }

    private String firstNonBlank(String first, String second) {
        if (!isBlank(first)) return first.trim();
        return isBlank(second) ? null : second.trim();
    }

    private LocalDate parseOptionalDate(String value) {
        if (isBlank(value)) return null;
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private boolean isSameDate(LocalDateTime value, LocalDate date) {
        return value != null && value.toLocalDate().equals(date);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
