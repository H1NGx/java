package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 预约 (文档 图40: Appointment)
 * 属性: appointmentId, patientId, doctorId, departmentId,
 *       appointmentDate, status, appointmentTime
 * 方法: updateStatus, getAppointmentByPatientId, getAppointmentByDoctorIdAndDate
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("appointments")
public class Appointment {
    @TableId(type = IdType.AUTO)
    private Long appointmentId;

    @TableField("patient_id")
    private Long patientId;

    @TableField("doctor_id")
    private Long doctorId;

    @TableField("department_id")
    private Long departmentId;

    @TableField("appointment_date")
    private LocalDateTime appointmentDate;

    private String status;

    @TableField(exist = false)
    private LocalDateTime appointmentTime;

    public void updateStatus(Long appointmentId, String status) {
        this.appointmentId = appointmentId;
        this.status = status;
    }

    public List<Appointment> getAppointmentByPatientId(Long patientId) {
        return List.of();
    }

    public List<Appointment> getAppointmentByDoctorIdAndDate(Long doctorId, String date) {
        return List.of();
    }
}
