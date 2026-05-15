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
 * 医生 (文档 图39: Doctor)
 * 属性: doctorId, departmentId, name, age, gender, contact, idCard
 * 方法: createMedicalRecord, createMedicationOrder, queryDailyAppointments,
 *       queryAllMedicationOrders, queryAllMedicalRecords,
 *       handlePatientAdmission, handlePatientDischarge, bindAccount
 */
@Data
@NoArgsConstructor
@TableName("doctors")
public class Doctor {
    @TableId(type = IdType.AUTO)
    private Long doctorId;

    @TableField("department_id")
    private Long departmentId;

    private String name;
    private Integer age;
    private String gender;
    private String contact;

    @TableField("id_card")
    private String idCard;

    @TableField(exist = false)
    private String departmentName;

    @TableField(exist = false)
    private Long accountId;

    @TableField(exist = false)
    private String username;

    @TableField(exist = false)
    private String loginStatus;

    @TableField(exist = false)
    private List<Long> nurseIds;

    @TableField(exist = false)
    private String nurseNames;

    public Doctor(Long doctorId, Long departmentId, String name, Integer age,
                  String gender, String contact, String idCard) {
        this.doctorId = doctorId;
        this.departmentId = departmentId;
        this.name = name;
        this.age = age;
        this.gender = gender;
        this.contact = contact;
        this.idCard = idCard;
    }

    public MedicalRecord createMedicalRecord(Long patientId, Long doctorId, String diagnosis,
                                              String treatmentPlan, String prescriptionContent,
                                              Long admissionId) {
        MedicalRecord record = new MedicalRecord();
        record.setPatientId(patientId);
        record.setDoctorId(doctorId);
        record.setRecordDate(LocalDateTime.now());
        record.setDiagnosis(diagnosis);
        record.setTreatmentPlan(treatmentPlan);
        record.setPrescriptionContent(prescriptionContent);
        record.setAdmissionId(admissionId);
        return record;
    }

    public MedicationOrder createMedicationOrder(Long patientId, Long doctorId,
                                                  Long pharmacyId, Long departmentId) {
        MedicationOrder order = new MedicationOrder();
        order.setPatientId(patientId);
        order.setDoctorId(doctorId);
        order.setPharmacyId(pharmacyId);
        order.setDepartmentId(departmentId);
        order.setOrderDate(LocalDateTime.now());
        order.setOrderPrice(0.0);
        order.setTotalPrice(0.0);
        order.setStatus("待取药");
        order.setPickupStatus("未取药");
        return order;
    }

    public List<Appointment> queryDailyAppointments(Long doctorId) {
        return List.of();
    }

    public List<MedicationOrder> queryAllMedicationOrders(Long doctorId) {
        return List.of();
    }

    public List<MedicalRecord> queryAllMedicalRecords(Long doctorId) {
        return List.of();
    }

    public AdmissionRecord handlePatientAdmission(Long patientId, Long wardId, String reason) {
        AdmissionRecord record = new AdmissionRecord();
        record.setPatientId(patientId);
        record.setWardId(wardId);
        record.setAdmissionDate(LocalDateTime.now());
        record.setAdmissionReason(reason);
        record.setStatus("住院中");
        return record;
    }

    public AdmissionRecord handlePatientDischarge(Long admissionId, LocalDateTime dischargeDate) {
        AdmissionRecord record = new AdmissionRecord();
        record.setAdmissionId(admissionId);
        record.setDischargeDate(dischargeDate);
        record.setStatus("已出院");
        return record;
    }

    public void bindAccount(Long doctorId, Long accountId) {
        this.doctorId = doctorId;
    }
}
