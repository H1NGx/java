package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 病人 (文档 图39: Patient)
 * 属性: patientId, name, age, gender, contact, idCard
 * 方法: createAppointment, queryMyAppointments, deleteMyAppointment,
 *       queryMyMedicalRecords, queryMyMedicationOrders, cancelAccount, bindAccount
 */
@Data
@NoArgsConstructor
@TableName("patients")
public class Patient {
    @TableId(type = IdType.AUTO)
    private Long patientId;

    private String name;
    private Integer age;
    private String gender;
    private String contact;

    @TableField("id_card")
    private String idCard;

    @TableField(exist = false)
    private Long accountId;

    @TableField(exist = false)
    private String username;

    @TableField(exist = false)
    private String loginStatus;

    public Patient(Long patientId, String name, Integer age, String gender,
                   String contact, String idCard) {
        this.patientId = patientId;
        this.name = name;
        this.age = age;
        this.gender = gender;
        this.contact = contact;
        this.idCard = idCard;
    }

    public Appointment createAppointment(Long patientId, Long doctorId, Long departmentId,
                                          LocalDateTime appointmentDate) {
        Appointment appointment = new Appointment();
        appointment.setPatientId(patientId);
        appointment.setDoctorId(doctorId);
        appointment.setDepartmentId(departmentId);
        appointment.setAppointmentDate(appointmentDate);
        appointment.setStatus("待就诊");
        return appointment;
    }

    public List<Appointment> queryMyAppointments(Long patientId) {
        return List.of();
    }

    public void deleteMyAppointment(Long appointmentId) {
    }

    public List<MedicalRecord> queryMyMedicalRecords(Long patientId) {
        return List.of();
    }

    public List<MedicationOrder> queryMyMedicationOrders(Long patientId) {
        return List.of();
    }

    public void cancelAccount(Long patientId, String password) {
    }

    public void bindAccount(Long patientId, Long accountId) {
    }
}
