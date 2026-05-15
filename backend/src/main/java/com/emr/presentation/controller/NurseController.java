package com.emr.presentation.controller;

import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.AdmissionRecord;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.CheckInRecord;
import com.emr.domain.entity.MedicationOrder;
import com.emr.domain.entity.NursingRecord;
import com.emr.domain.entity.OrderDetail;
import com.emr.infrastructure.mapper.AdmissionNurseRelationMapper;
import com.emr.infrastructure.mapper.AdmissionRecordMapper;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.CheckInRecordMapper;
import com.emr.infrastructure.mapper.DoctorNurseRelationMapper;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
import com.emr.infrastructure.mapper.NursingRecordMapper;
import com.emr.infrastructure.mapper.OrderDetailMapper;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/nurse")
@RequiredArgsConstructor
public class NurseController {

    private final AppointmentMapper appointmentMapper;
    private final CheckInRecordMapper checkInRecordMapper;
    private final DoctorNurseRelationMapper doctorNurseRelationMapper;
    private final MedicationOrderMapper medicationOrderMapper;
    private final OrderDetailMapper orderDetailMapper;
    private final AdmissionRecordMapper admissionRecordMapper;
    private final AdmissionNurseRelationMapper admissionNurseRelationMapper;
    private final NursingRecordMapper nursingRecordMapper;

    @GetMapping("/check-ins/today")
    public ActionResult getTodayCheckIns(HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        List<Appointment> queue = checkInRecordMapper.getTodayQueueByNurseId(nurseId, LocalDate.now());
        return ActionResult.ok("ok", Map.of("appointments", queue));
    }

    @PostMapping("/check-ins/{appointmentId}")
    @Transactional
    public ActionResult checkIn(@PathVariable Long appointmentId, HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) return ActionResult.fail("预约不存在");
        ActionResult accessDenied = requireAssignedDoctor(nurseId, appointment.getDoctorId());
        if (accessDenied != null) return accessDenied;
        if (!Objects.equals(LocalDate.now(), appointment.getAppointmentDate().toLocalDate())) {
            return ActionResult.fail("只能为当天预约签到");
        }
        if (!"待就诊".equals(appointment.getStatus())) {
            return ActionResult.fail("只有待就诊预约可以签到");
        }

        CheckInRecord existing = checkInRecordMapper.getByAppointmentId(appointmentId);
        if (existing != null) {
            return ActionResult.ok("该预约已签到", Map.of("checkIn", existing));
        }

        LocalDate today = LocalDate.now();
        int sequenceNo = checkInRecordMapper.getMaxSequenceNo(appointment.getDoctorId(), today) + 1;
        CheckInRecord record = new CheckInRecord();
        record.setAppointmentId(appointmentId);
        record.setPatientId(appointment.getPatientId());
        record.setDoctorId(appointment.getDoctorId());
        record.setNurseId(nurseId);
        record.setCheckInDate(today);
        record.setSequenceNo(sequenceNo);
        record.setCheckInTime(LocalDateTime.now());
        record.setStatus("已签到");
        checkInRecordMapper.insert(record);
        appointmentMapper.updateStatus(appointmentId, "已签到");
        return ActionResult.ok("签到成功", Map.of("checkIn", record));
    }

    @PutMapping("/check-ins/{appointmentId}/start")
    @Transactional
    public ActionResult startConsultation(@PathVariable Long appointmentId, HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) return ActionResult.fail("预约不存在");
        ActionResult accessDenied = requireAssignedDoctor(nurseId, appointment.getDoctorId());
        if (accessDenied != null) return accessDenied;
        if (!"已签到".equals(appointment.getStatus())) {
            return ActionResult.fail("只有已签到预约可以开始就诊");
        }
        CheckInRecord record = checkInRecordMapper.getByAppointmentId(appointmentId);
        if (record == null) return ActionResult.fail("请先完成签到");
        appointmentMapper.updateStatus(appointmentId, "就诊中");
        checkInRecordMapper.updateStatusByAppointmentId(appointmentId, "就诊中");
        return ActionResult.ok("已开始就诊");
    }

    @GetMapping("/drug-orders")
    public ActionResult getDrugOrders(@RequestParam(required = false) String patientName,
                                      HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        List<MedicationOrder> orders = isBlank(patientName)
                ? medicationOrderMapper.getOrderByNurseId(nurseId)
                : medicationOrderMapper.getOrderByNurseIdAndName(nurseId, patientName.trim());
        return ActionResult.ok("ok", Map.of("orders", orders));
    }

    @GetMapping("/drug-orders/{orderId}")
    public ActionResult getDrugOrderDetail(@PathVariable Long orderId, HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        if (medicationOrderMapper.countOrderAssignedToNurse(orderId, nurseId) <= 0) {
            return ActionResult.fail("无权查看该药品订单");
        }
        MedicationOrder order = medicationOrderMapper.getOrderDetailById(orderId);
        List<OrderDetail> details = orderDetailMapper.getDetailByOrderId(orderId);
        return ActionResult.ok("ok", Map.of("order", order, "details", details));
    }

    @PutMapping("/drug-orders/{orderId}/pickup")
    public ActionResult confirmPickup(@PathVariable Long orderId, HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        if (medicationOrderMapper.countOrderAssignedToNurse(orderId, nurseId) <= 0) {
            return ActionResult.fail("无权确认该药品订单");
        }
        MedicationOrder order = medicationOrderMapper.selectById(orderId);
        if (order == null) return ActionResult.fail("订单不存在");
        if ("已完成".equals(order.getStatus()) || "已取药".equals(order.getPickupStatus())) {
            return ActionResult.fail("该订单已取药");
        }
        if (!"待取药".equals(order.getStatus())) {
            return ActionResult.fail("只有待取药订单可以确认取药");
        }
        medicationOrderMapper.updatePickupByNurse(orderId, "已完成", "已取药", nurseId, LocalDateTime.now());
        return ActionResult.ok("取药确认成功", Map.of("orderStatus", "已完成", "pickupStatus", "已取药"));
    }

    @GetMapping("/inpatients")
    public ActionResult getInpatients(HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        List<AdmissionRecord> inpatients = admissionRecordMapper.getActiveAdmissionsByNurseId(nurseId);
        return ActionResult.ok("ok", Map.of("inpatients", inpatients));
    }

    @GetMapping("/nursing-records")
    public ActionResult getNursingRecords(@RequestParam Long admissionId, HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        if (!hasAdmissionAccess(nurseId, admissionId)) return ActionResult.fail("无权查看该住院护理记录");
        return ActionResult.ok("ok", Map.of("records", nursingRecordMapper.getByAdmissionId(admissionId)));
    }

    @PostMapping("/nursing-records")
    public ActionResult createNursingRecord(@RequestBody Map<String, Object> body, HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        Long admissionId = parseLong(body.get("admissionId"));
        if (admissionId == null) return ActionResult.fail("请选择住院记录");
        if (!hasAdmissionAccess(nurseId, admissionId)) return ActionResult.fail("无权记录该患者护理信息");
        AdmissionRecord admission = admissionRecordMapper.getAdmissionDetailById(admissionId);
        if (admission == null) return ActionResult.fail("住院记录不存在");
        String content = asString(body.get("content"));
        if (isBlank(content)) return ActionResult.fail("护理内容不能为空");

        NursingRecord record = new NursingRecord();
        record.setAdmissionId(admissionId);
        record.setNurseId(nurseId);
        record.setPatientId(admission.getPatientId());
        record.setCareTime(LocalDateTime.now());
        record.setVitalSigns(asString(body.get("vitalSigns")));
        record.setContent(content.trim());
        nursingRecordMapper.insert(record);
        return ActionResult.ok("护理记录已保存", Map.of("record", record));
    }

    private Long getNurseId(HttpSession session) {
        return (Long) session.getAttribute("nurseUserId");
    }

    private ActionResult requireAssignedDoctor(Long nurseId, Long doctorId) {
        return doctorNurseRelationMapper.countByDoctorAndNurse(doctorId, nurseId) > 0
                ? null
                : ActionResult.fail("该医生未分配给当前护士");
    }

    private boolean hasAdmissionAccess(Long nurseId, Long admissionId) {
        if (admissionNurseRelationMapper.countByAdmissionAndNurse(admissionId, nurseId) > 0) {
            return true;
        }
        return admissionRecordMapper.getActiveAdmissionsByNurseId(nurseId).stream()
                .anyMatch(item -> Objects.equals(item.getAdmissionId(), admissionId));
    }

    private Long parseLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.longValue();
        String text = value.toString().trim();
        return text.isEmpty() ? null : Long.valueOf(text);
    }

    private String asString(Object value) {
        return value == null ? null : value.toString();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
