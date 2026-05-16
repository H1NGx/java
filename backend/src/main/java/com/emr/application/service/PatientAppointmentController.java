package com.emr.application.service;

import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.CheckInRecord;
import com.emr.domain.entity.Department;
import com.emr.domain.entity.Doctor;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.AdmissionRecordMapper;
import com.emr.infrastructure.mapper.CheckInRecordMapper;
import com.emr.infrastructure.mapper.DepartmentMapper;
import com.emr.infrastructure.mapper.DoctorAccountMapper;
import com.emr.infrastructure.mapper.DoctorMapper;
import com.emr.infrastructure.mapper.DoctorNurseRelationMapper;
import com.emr.infrastructure.mapper.MedicalRecordMapper;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 病人预约控制类 (任务书预约/取消预约顺序图与活动图)
 * 方法: getDepartmentList, getDoctorsByDeptId, getAppointmentByPatientId,
 *       createAppointment, cancelAppointmentById, updateStatus
 */
@Service
@RequiredArgsConstructor
public class PatientAppointmentController {

    private static final int DOCTOR_DAILY_LIMIT = 20;

    private final DepartmentMapper departmentMapper;
    private final DoctorMapper doctorMapper;
    private final DoctorAccountMapper doctorAccountMapper;
    private final AppointmentMapper appointmentMapper;
    private final DoctorNurseRelationMapper doctorNurseRelationMapper;
    private final CheckInRecordMapper checkInRecordMapper;
    private final MedicalRecordMapper medicalRecordMapper;
    private final MedicationOrderMapper medicationOrderMapper;
    private final AdmissionRecordMapper admissionRecordMapper;

    @Transactional
    public ActionResult createAppointment(Long patientId, Long doctorId, Long departmentId,
                                           LocalDateTime appointmentDate) {
        if (patientId == null || doctorId == null || departmentId == null || appointmentDate == null) {
            return ActionResult.fail("预约信息不完整");
        }
        if (appointmentDate.isBefore(LocalDateTime.now())) {
            return ActionResult.fail("不能预约过去的时间");
        }

        Department department = departmentMapper.selectById(departmentId);
        if (department == null) return ActionResult.fail("科室不存在");
        Doctor doctor = doctorMapper.selectById(doctorId);
        if (doctor == null) return ActionResult.fail("医生不存在");
        if (doctorAccountMapper.getByDoctorId(doctorId) == null) {
            return ActionResult.fail("该医生账号已注销，不能预约");
        }
        if (!departmentId.equals(doctor.getDepartmentId())) {
            return ActionResult.fail("所选医生不属于该科室");
        }
        if (doctorNurseRelationMapper.countActiveNursesByDoctorId(doctorId) != 1) {
            return ActionResult.fail("医生负责护士配置异常，请联系管理员");
        }

        String dateStr = appointmentDate.toLocalDate().toString();
        if (appointmentMapper.countPatientDoctorSameDay(doctorId, patientId, dateStr) > 0) {
            return ActionResult.fail("您已预约过该医生的此日期");
        }
        if (appointmentMapper.countDoctorDailyAppointments(doctorId, dateStr) >= DOCTOR_DAILY_LIMIT) {
            return ActionResult.fail("该医生该日预约已满");
        }

        Appointment appointment = new Appointment();
        appointment.setPatientId(patientId);
        appointment.setDoctorId(doctorId);
        appointment.setDepartmentId(departmentId);
        appointment.setAppointmentDate(appointmentDate);
        appointment.setStatus("待就诊");
        appointmentMapper.insert(appointment);

        return ActionResult.ok("预约成功", Map.of("appointmentId", appointment.getAppointmentId()));
    }

    @Transactional
    public ActionResult selfCheckIn(Long patientId, Long appointmentId) {
        if (patientId == null || appointmentId == null) {
            return ActionResult.fail("签到信息不完整");
        }
        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) return ActionResult.fail("预约不存在");
        if (!appointment.getPatientId().equals(patientId)) return ActionResult.fail("无权签到此预约");
        if (appointment.getAppointmentDate() == null
                || !LocalDate.now().equals(appointment.getAppointmentDate().toLocalDate())) {
            return ActionResult.fail("只能为当天预约签到");
        }
        CheckInRecord existing = checkInRecordMapper.getByAppointmentId(appointmentId);
        if (existing != null) {
            return ActionResult.ok("该预约已签到", Map.of("checkIn", existing));
        }
        if (!"待就诊".equals(appointment.getStatus())) {
            return ActionResult.fail("只有待就诊预约可以签到");
        }

        List<Long> nurseIds = doctorNurseRelationMapper.getActiveNurseIdsByDoctorId(appointment.getDoctorId());
        if (nurseIds.size() != 1) {
            return ActionResult.fail("医生负责护士配置异常，请联系管理员");
        }

        LocalDate today = LocalDate.now();
        Long nurseId = nurseIds.get(0);
        int sequenceNo = checkInRecordMapper.getMaxSequenceNoByNurseId(nurseId, today) + 1;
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

    @Transactional
    public ActionResult cancelAppointmentById(Long appointmentId, Long patientId) {
        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) return ActionResult.fail("预约不存在");
        if (!appointment.getPatientId().equals(patientId)) return ActionResult.fail("无权取消此预约");
        if (!"待就诊".equals(appointment.getStatus())) {
            return ActionResult.fail("只有待就诊预约可以取消");
        }
        if (appointment.getAppointmentDate() != null
                && appointment.getAppointmentDate().toLocalDate().isBefore(LocalDate.now())) {
            return ActionResult.fail("已过就诊日期，不能取消预约");
        }

        updateStatus(appointmentId, "已取消");
        return ActionResult.ok("预约已取消");
    }

    @Transactional
    public ActionResult deleteAppointmentById(Long appointmentId, Long patientId) {
        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) return ActionResult.fail("预约不存在");
        if (!appointment.getPatientId().equals(patientId)) return ActionResult.fail("无权删除此预约");
        if ("待就诊".equals(appointment.getStatus())) {
            return ActionResult.fail("请先取消预约，再删除记录");
        }
        medicationOrderMapper.clearAppointmentId(appointmentId);
        medicalRecordMapper.clearAppointmentId(appointmentId);
        admissionRecordMapper.clearAppointmentId(appointmentId);
        appointmentMapper.deleteById(appointmentId);
        return ActionResult.ok("预约记录已删除");
    }

    public List<Department> getDepartmentList() {
        return departmentMapper.selectList(null);
    }

    public List<Doctor> getDoctorsByDeptId(Long departmentId) {
        return doctorMapper.getDoctorsByDeptId(departmentId);
    }

    public List<Appointment> getAppointmentByPatientId(Long patientId) {
        return appointmentMapper.getAppointmentByPatientId(patientId);
    }

    public void updateStatus(Long appointmentId, String status) {
        appointmentMapper.updateStatus(appointmentId, status);
    }
}
