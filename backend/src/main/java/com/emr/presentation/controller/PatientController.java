package com.emr.presentation.controller;

import com.emr.application.dto.*;
import com.emr.application.service.*;
import com.emr.domain.entity.*;
import com.emr.infrastructure.mapper.*;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
public class PatientController {

    private final PatientAppointmentController appointmentController;
    private final PatientOrderController orderController;
    private final PatientInfoController infoController;
    private final PatientMapper patientMapper;
    private final AppointmentMapper appointmentMapper;
    private final MedicalRecordMapper medicalRecordMapper;
    private final MedicationOrderMapper medicationOrderMapper;
    private final OrderDetailMapper orderDetailMapper;
    private final AdmissionRecordMapper admissionRecordMapper;
    private final WardMapper wardMapper;

    private Long getPatientId(HttpSession session) {
        return (Long) session.getAttribute("userId");
    }

    // === 图33/34 病人预约管理 ===
    @GetMapping("/appointments")
    public ActionResult getAppointments(HttpSession session) {
        Long patientId = getPatientId(session);
        // 图34: getAppointmentByPatientId
        List<Appointment> appointments = appointmentController.getAppointmentByPatientId(patientId);
        return ActionResult.ok("ok", Map.of("appointments", appointments));
    }

    @PostMapping("/appointments")
    public ActionResult createAppointment(@RequestBody Map<String, Object> body, HttpSession session) {
        // 图33: createAppointment
        Long patientId = getPatientId(session);
        Long doctorId = Long.valueOf(body.get("doctorId").toString());
        Long departmentId = Long.valueOf(body.get("departmentId").toString());
        String dateStr = (String) body.get("appointmentDate");
        LocalDateTime appointmentDate = LocalDateTime.parse(dateStr,
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        return appointmentController.createAppointment(patientId, doctorId, departmentId, appointmentDate);
    }

    @PutMapping("/appointments/{id}/cancel")
    public ActionResult cancelAppointment(@PathVariable Long id, HttpSession session) {
        // 图34: cancelAppointmentById
        Long patientId = getPatientId(session);
        return appointmentController.cancelAppointmentById(id, patientId);
    }

    // === 图24 病人查看医疗记录 ===
    @GetMapping("/medical-records")
    public ActionResult getMedicalRecords(@RequestParam(required = false) String date,
                                           HttpSession session) {
        Long patientId = getPatientId(session);
        // 图24: getMedicalRecordByPatientId → getMedicalRecordByPatientIdAndDate
        List<MedicalRecord> records = medicalRecordMapper.getRecordByPatientId(patientId);
        return ActionResult.ok("ok", Map.of("records", records));
    }

    @GetMapping("/medical-records/{id}")
    public ActionResult getMedicalRecordDetail(@PathVariable Long id, HttpSession session) {
        // 图24: getMedicalRecordDetailById
        MedicalRecord record = medicalRecordMapper.getMedicalRecordDetailById(id);
        if (record == null) return ActionResult.fail("未找到医疗记录");
        return ActionResult.ok("ok", Map.of("record", record));
    }

    // === 图23/30 病人药品订单 ===
    @GetMapping("/drug-orders")
    public ActionResult getDrugOrders(@RequestParam(required = false) String doctorName,
                                       HttpSession session) {
        Long patientId = getPatientId(session);
        // 图23: getMedicationOrderByPatientId
        List<MedicationOrder> orders = orderController.getMedicationOrderByPatientId(patientId);
        return ActionResult.ok("ok", Map.of("orders", orders));
    }

    @GetMapping("/drug-orders/{id}")
    public ActionResult getDrugOrderDetail(@PathVariable Long id, HttpSession session) {
        MedicationOrder order = orderController.getMedicationOrderDetailById(id);
        if (order == null) return ActionResult.fail("未找到订单信息");
        List<OrderDetail> details = orderDetailMapper.getDetailByOrderId(id);
        return ActionResult.ok("ok", Map.of("order", order, "details", details));
    }

    @PutMapping("/drug-orders/{id}/pickup")
    public ActionResult confirmPickup(@PathVariable Long id, HttpSession session) {
        // 图30: SubmitRequest → updateStatus(orderId, "已完成")
        Long patientId = getPatientId(session);
        return orderController.updateStatus(id, "已完成", patientId);
    }

    // === 图32 病人个人信息 ===
    @GetMapping("/profile")
    public ActionResult getProfile(HttpSession session) {
        Long patientId = getPatientId(session);
        Patient patient = patientMapper.getByPatientId(patientId);
        if (patient == null) return ActionResult.fail("未找到患者信息");
        return ActionResult.ok("ok", Map.of("patient", patient));
    }

    @PutMapping("/profile")
    public ActionResult updateProfile(@RequestBody Map<String, String> body, HttpSession session) {
        Long patientId = getPatientId(session);
        String newContact = body.get("newContact");
        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");
        return infoController.updateUserInfo(patientId, newContact, oldPassword, newPassword);
    }

    @DeleteMapping("/profile")
    public ActionResult deleteProfile(@RequestBody Map<String, String> body, HttpSession session) {
        Long patientId = getPatientId(session);
        String password = body.get("password");
        ActionResult result = infoController.deleteAccount(patientId, password);
        if (result.isSuccess()) session.invalidate();
        return result;
    }

    @GetMapping("/wards")
    public List<Ward> getWards() {
        return wardMapper.selectList(null);
    }
}
