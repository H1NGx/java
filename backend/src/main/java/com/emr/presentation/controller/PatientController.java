package com.emr.presentation.controller;

import com.emr.application.dto.ActionResult;
import com.emr.application.service.PatientAppointmentController;
import com.emr.application.service.PatientInfoController;
import com.emr.application.service.PatientOrderController;
import com.emr.application.service.PatientRecordController;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.MedicalRecord;
import com.emr.domain.entity.MedicationOrder;
import com.emr.domain.entity.OrderDetail;
import com.emr.domain.entity.Patient;
import com.emr.domain.entity.Ward;
import com.emr.infrastructure.mapper.OrderDetailMapper;
import com.emr.infrastructure.mapper.PatientMapper;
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

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
public class PatientController {

    private final PatientAppointmentController appointmentController;
    private final PatientOrderController orderController;
    private final PatientInfoController infoController;
    private final PatientRecordController recordController;
    private final PatientMapper patientMapper;
    private final OrderDetailMapper orderDetailMapper;
    private final WardMapper wardMapper;

    private Long getPatientId(HttpSession session) {
        Long patientId = (Long) session.getAttribute("patientUserId");
        if (patientId != null) return patientId;
        return "patient".equals(session.getAttribute("role")) ? (Long) session.getAttribute("userId") : null;
    }

    @GetMapping("/appointments")
    public ActionResult getAppointments(HttpSession session) {
        Long patientId = getPatientId(session);
        List<Appointment> appointments = appointmentController.getAppointmentByPatientId(patientId);
        return ActionResult.ok("ok", Map.of("appointments", appointments));
    }

    @PostMapping("/appointments")
    public ActionResult createAppointment(@RequestBody Map<String, Object> body, HttpSession session) {
        Long patientId = getPatientId(session);
        Long doctorId = parseLong(body.get("doctorId"));
        Long departmentId = parseLong(body.get("departmentId"));
        LocalDateTime appointmentDate = parseDateTime(body.get("appointmentDate"));
        return appointmentController.createAppointment(patientId, doctorId, departmentId, appointmentDate);
    }

    @PutMapping("/appointments/{id}/cancel")
    public ActionResult cancelAppointment(@PathVariable Long id, HttpSession session) {
        Long patientId = getPatientId(session);
        return appointmentController.cancelAppointmentById(id, patientId);
    }

    @PostMapping("/appointments/{id}/check-in")
    public ActionResult selfCheckIn(@PathVariable Long id, HttpSession session) {
        Long patientId = getPatientId(session);
        return appointmentController.selfCheckIn(patientId, id);
    }

    @DeleteMapping("/appointments/{id}")
    public ActionResult deleteAppointment(@PathVariable Long id, HttpSession session) {
        Long patientId = getPatientId(session);
        return appointmentController.deleteAppointmentById(id, patientId);
    }

    @GetMapping("/medical-records")
    public ActionResult getMedicalRecords(@RequestParam(required = false) String date,
                                           HttpSession session) {
        Long patientId = getPatientId(session);
        List<MedicalRecord> records = recordController.getMedicalRecordByPatientIdAndDate(patientId, date);
        return ActionResult.ok("ok", Map.of("records", records));
    }

    @GetMapping("/medical-records/{id}")
    public ActionResult getMedicalRecordDetail(@PathVariable Long id, HttpSession session) {
        Long patientId = getPatientId(session);
        MedicalRecord record = recordController.getMedicalRecordDetailById(id);
        if (record == null || !Objects.equals(record.getPatientId(), patientId)) {
            return ActionResult.fail("未找到医疗记录");
        }
        List<String> medications = orderDetailMapper.getMedicationNamesByMedicalRecordId(id);
        return ActionResult.ok("ok", Map.of("record", record, "medications", medications));
    }

    @GetMapping("/drug-orders")
    public ActionResult getDrugOrders(@RequestParam(required = false) String doctorName,
                                        HttpSession session) {
        Long patientId = getPatientId(session);
        List<MedicationOrder> orders = orderController.getMedicationOrderByPatientId(patientId);
        if (doctorName != null && !doctorName.trim().isEmpty()) {
            String keyword = doctorName.trim();
            orders = orders.stream()
                    .filter(order -> order.getDoctorName() != null && order.getDoctorName().contains(keyword))
                    .toList();
        }
        return ActionResult.ok("ok", Map.of("orders", orders));
    }

    @GetMapping("/drug-orders/{id}")
    public ActionResult getDrugOrderDetail(@PathVariable Long id, HttpSession session) {
        Long patientId = getPatientId(session);
        MedicationOrder order = orderController.getMedicationOrderDetailById(id);
        if (order == null || !Objects.equals(order.getPatientId(), patientId)) return ActionResult.fail("未找到订单信息");
        List<OrderDetail> details = orderDetailMapper.getDetailByOrderId(id);
        return ActionResult.ok("ok", Map.of("order", order, "details", details));
    }

    @PutMapping("/drug-orders/{id}/pickup")
    public ActionResult confirmPickup(@PathVariable Long id, HttpSession session) {
        return ActionResult.fail("患者不能自行确认取药，请由护士完成取药确认");
    }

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

    private Long parseLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.longValue();
        String text = value.toString().trim();
        return text.isEmpty() ? null : Long.valueOf(text);
    }

    private LocalDateTime parseDateTime(Object value) {
        if (value == null) return null;
        String text = value.toString().trim();
        if (text.isEmpty()) return null;
        if (text.length() == 10) {
            return LocalDateTime.parse(text + " 23:59:59", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }
        return LocalDateTime.parse(text, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

}
