package com.emr.application.service;

import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.Department;
import com.emr.domain.entity.Doctor;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.AdmissionRecordMapper;
import com.emr.infrastructure.mapper.DepartmentMapper;
import com.emr.infrastructure.mapper.DoctorMapper;
import com.emr.infrastructure.mapper.MedicalRecordMapper;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    private static final int DOCTOR_DAILY_LIMIT = 2;

    private final DepartmentMapper departmentMapper;
    private final DoctorMapper doctorMapper;
    private final AppointmentMapper appointmentMapper;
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
        if (!departmentId.equals(doctor.getDepartmentId())) {
            return ActionResult.fail("所选医生不属于该科室");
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
    public ActionResult cancelAppointmentById(Long appointmentId, Long patientId) {
        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) return ActionResult.fail("预约不存在");
        if (!appointment.getPatientId().equals(patientId)) return ActionResult.fail("无权取消此预约");
        if (!"待就诊".equals(appointment.getStatus())) {
            return ActionResult.fail("只有待就诊预约可以取消");
        }
        if (appointment.getAppointmentDate() != null && appointment.getAppointmentDate().isBefore(LocalDateTime.now())) {
            return ActionResult.fail("已到或已过就诊时间，不能取消预约");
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
