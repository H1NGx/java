package com.emr.presentation.controller;

import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.AdmissionRecord;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.CheckInRecord;
import com.emr.domain.entity.MedicationOrder;
import com.emr.domain.entity.Nurse;
import com.emr.domain.entity.NurseAccount;
import com.emr.domain.entity.NursingRecord;
import com.emr.domain.entity.OrderDetail;
import com.emr.infrastructure.mapper.AdmissionNurseRelationMapper;
import com.emr.infrastructure.mapper.AdmissionRecordMapper;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.CheckInRecordMapper;
import com.emr.infrastructure.mapper.DoctorNurseRelationMapper;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
import com.emr.infrastructure.mapper.NurseAccountMapper;
import com.emr.infrastructure.mapper.NurseMapper;
import com.emr.infrastructure.mapper.NursingRecordMapper;
import com.emr.infrastructure.mapper.OrderDetailMapper;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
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
    private final NurseMapper nurseMapper;
    private final NurseAccountMapper nurseAccountMapper;

    @GetMapping("/profile")
    public ActionResult getProfile(HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        Nurse nurse = nurseMapper.getByNurseId(nurseId);
        if (nurse == null) return ActionResult.fail("未找到护士信息");
        attachAccountAndDoctors(nurse);
        return ActionResult.ok("ok", Map.of("nurse", nurse));
    }

    @PutMapping("/profile")
    @Transactional
    public ActionResult updateProfile(@RequestBody Map<String, String> body, HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        Nurse nurse = nurseMapper.getByNurseId(nurseId);
        if (nurse == null) return ActionResult.fail("未找到护士信息");

        String newContact = body.get("newContact");
        if (!isBlank(newContact)) {
            nurse.setContact(newContact.trim());
            nurseMapper.updateById(nurse);
        }

        String newPassword = body.get("newPassword");
        if (!isBlank(newPassword)) {
            NurseAccount account = nurseAccountMapper.getByNurseId(nurseId);
            if (account == null) return ActionResult.fail("账户信息不存在");
            if (!account.verifyPassword(body.get("oldPassword"))) {
                return ActionResult.fail("原密码错误");
            }
            account.setPassword(newPassword.trim());
            nurseAccountMapper.updateById(account);
        }

        return ActionResult.ok("个人信息修改成功");
    }

    @DeleteMapping("/profile")
    @Transactional
    public ActionResult deleteProfile(@RequestBody Map<String, String> body, HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        NurseAccount account = nurseAccountMapper.getByNurseId(nurseId);
        if (account == null) return ActionResult.fail("账户不存在");
        if (!account.verifyPassword(body == null ? null : body.get("password"))) {
            return ActionResult.fail("密码验证失败");
        }
        nurseAccountMapper.deleteById(account.getAccountId());
        session.invalidate();
        return ActionResult.ok("账号注销成功，历史护理记录已保留");
    }

    @GetMapping("/check-ins/today")
    public ActionResult getTodayCheckIns(@RequestParam(required = false) String date,
                                         HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        LocalDate queueDate;
        try {
            queueDate = isBlank(date) ? LocalDate.now() : LocalDate.parse(date);
        } catch (DateTimeParseException ex) {
            return ActionResult.fail("日期格式错误");
        }
        List<Appointment> queue = checkInRecordMapper.getTodayQueueByNurseId(nurseId, queueDate);
        return ActionResult.ok("ok", Map.of("appointments", queue));
    }

    @PostMapping("/check-ins/{appointmentId}")
    @Transactional
    public ActionResult checkIn(@PathVariable Long appointmentId, HttpSession session) {
        return ActionResult.fail("签到需要由患者本人在预约管理中完成");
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
        if (appointmentMapper.countOtherInConsultation(appointment.getDoctorId(), appointmentId) > 0) {
            return ActionResult.fail("该医生当前已有正在就诊患者，请先完成当前就诊后再安排下一位");
        }
        CheckInRecord record = checkInRecordMapper.getByAppointmentId(appointmentId);
        if (record == null) return ActionResult.fail("请先完成签到");
        appointmentMapper.updateStatus(appointmentId, "就诊中");
        checkInRecordMapper.updateStatusByAppointmentId(appointmentId, "就诊中");
        return ActionResult.ok("已开始就诊");
    }

    @GetMapping("/drug-orders")
    public ActionResult getDrugOrders(@RequestParam(required = false) String patientName,
                                      @RequestParam(required = false) String date,
                                      HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        List<MedicationOrder> orders = isBlank(patientName)
                ? medicationOrderMapper.getOrderByNurseId(nurseId)
                : medicationOrderMapper.getOrderByNurseIdAndName(nurseId, patientName.trim());
        LocalDate queryDate = parseOptionalDate(date);
        if (!isBlank(date) && queryDate == null) return ActionResult.fail("日期格式错误");
        if (queryDate != null) {
            orders = orders.stream()
                    .filter(order -> isSameDate(order.getOrderDate(), queryDate))
                    .toList();
        }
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
    public ActionResult getInpatients(@RequestParam(required = false) String status,
                                      @RequestParam(required = false) String admissionDate,
                                      HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        LocalDate queryDate = parseOptionalDate(admissionDate);
        if (!isBlank(admissionDate) && queryDate == null) return ActionResult.fail("日期格式错误");
        List<AdmissionRecord> inpatients = admissionRecordMapper.getAdmissionsByNurseId(
                nurseId,
                normalizeStatus(status),
                queryDate == null ? null : queryDate.toString()
        );
        return ActionResult.ok("ok", Map.of("inpatients", inpatients));
    }

    @GetMapping("/nursing-records")
    public ActionResult getNursingRecords(@RequestParam Long admissionId,
                                          @RequestParam(required = false) String date,
                                          HttpSession session) {
        Long nurseId = getNurseId(session);
        if (nurseId == null) return ActionResult.fail("无护士权限");
        if (!hasAdmissionAccess(nurseId, admissionId)) return ActionResult.fail("无权查看该住院护理记录");
        LocalDate queryDate = parseOptionalDate(date);
        if (!isBlank(date) && queryDate == null) return ActionResult.fail("日期格式错误");
        List<NursingRecord> records = nursingRecordMapper.getByAdmissionId(admissionId);
        if (queryDate != null) {
            records = records.stream()
                    .filter(record -> isSameDate(record.getCareTime(), queryDate))
                    .toList();
        }
        return ActionResult.ok("ok", Map.of("records", records));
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
        if (admission.getDischargeDate() != null || "已出院".equals(admission.getStatus())) {
            return ActionResult.fail("患者已出院，护理记录只允许查看，不能继续新增");
        }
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
        Long nurseId = (Long) session.getAttribute("nurseUserId");
        if (nurseId != null) return nurseId;
        return "nurse".equals(session.getAttribute("role")) ? (Long) session.getAttribute("userId") : null;
    }

    private void attachAccountAndDoctors(Nurse nurse) {
        NurseAccount account = nurseAccountMapper.getByNurseId(nurse.getNurseId());
        if (account != null) {
            nurse.setAccountId(account.getAccountId());
            nurse.setUsername(account.getUsername());
            nurse.setLoginStatus(account.getLoginStatus());
        }
        nurse.setDoctorIds(doctorNurseRelationMapper.getDoctorIdsByNurseId(nurse.getNurseId()));
        nurse.setDoctorNames(doctorNurseRelationMapper.getDoctorNamesByNurseId(nurse.getNurseId()));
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
        return admissionRecordMapper.getAdmissionsByNurseId(nurseId, null, null).stream()
                .anyMatch(item -> Objects.equals(item.getAdmissionId(), admissionId));
    }

    private String normalizeStatus(String status) {
        if (isBlank(status) || "全部".equals(status)) return null;
        return status.trim();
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
