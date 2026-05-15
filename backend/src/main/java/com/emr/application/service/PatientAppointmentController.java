package com.emr.application.service;

import com.emr.domain.entity.*;
import com.emr.infrastructure.mapper.*;
import com.emr.application.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 病人预约控制类 (文档 图33 预约, 图34 取消预约, 图44)
 * 方法: getDepartmentList, getDoctorsByDeptId, getAppointmentByPatientId,
 *       createAppointment, cancelAppointmentById, updateStatus
 */
@Service
@RequiredArgsConstructor
public class PatientAppointmentController {

    private final DepartmentMapper departmentMapper;
    private final DoctorMapper doctorMapper;
    private final AppointmentMapper appointmentMapper;

    /**
     * 图33: ShowPage → getDepartmentList → getDoctorsByDeptId → PassFilterCriteria
     *       → getAppointmentByDoctorIdAndDate → SubmitAppointmentRequest
     *       → CheckAppointmentState → createAppointment
     */
    @Transactional
    public ActionResult createAppointment(Long patientId, Long doctorId, Long departmentId,
                                           LocalDateTime appointmentDate) {
        // Check duplicate (图33: CheckAppointmentState)
        String dateStr = appointmentDate.toLocalDate().toString();
        List<Appointment> existing = appointmentMapper.getAppointmentByDoctorIdAndDate(doctorId, dateStr);
        for (Appointment a : existing) {
            if (a.getPatientId().equals(patientId)) {
                return ActionResult.fail("您已预约过该医生的此日期");
            }
        }

        // Check doctor capacity (max 2 per day)
        if (existing.size() >= 2) {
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

    /**
     * 图34: getAppointmentByPatientId → TransmitCancellationRequest → getAppointmentById
     *       → CheckTreatmentState → updateStatus("已取消")
     */
    @Transactional
    public ActionResult cancelAppointmentById(Long appointmentId, Long patientId) {
        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) return ActionResult.fail("预约不存在");
        if (!appointment.getPatientId().equals(patientId)) return ActionResult.fail("无权取消此预约");
        if ("已完成".equals(appointment.getStatus()) || "已取消".equals(appointment.getStatus())) {
            return ActionResult.fail("该预约无法取消");
        }

        updateStatus(appointmentId, "已取消");
        return ActionResult.ok("预约已取消");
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
