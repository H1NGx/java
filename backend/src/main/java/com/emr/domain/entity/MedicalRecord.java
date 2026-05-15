package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;

/**
 * 医疗记录 (任务书类图 MedicalRecord)
 * 属性: recordId, patientId, doctorId, appointmentId, recordDate,
 *       diagnosis, treatmentPlan, prescriptionContent, admissionId, status, endAt
 * 方法: getRecordByPatientId, getRecordByPatientName
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("medical_records")
public class MedicalRecord {
    @TableId(type = IdType.AUTO)
    private Long recordId;

    @TableField("patient_id")
    private Long patientId;

    @TableField("doctor_id")
    private Long doctorId;

    @TableField("appointment_id")
    private Long appointmentId;

    @TableField("record_date")
    private LocalDateTime recordDate;

    private String diagnosis;

    @TableField("treatment_plan")
    private String treatmentPlan;

    @TableField("prescription_content")
    private String prescriptionContent;

    @TableField("admission_id")
    private Long admissionId;

    private String status;

    @TableField("end_at")
    private LocalDateTime endAt;

    @TableField(exist = false)
    private String patientName;

    @TableField(exist = false)
    private Integer patientAge;

    @TableField(exist = false)
    private String patientGender;

    @TableField(exist = false)
    private String patientIdCard;

    @TableField(exist = false)
    private String doctorName;

    @TableField(exist = false)
    private String departmentName;

    @TableField(exist = false)
    private String wardType;

    @TableField(exist = false)
    private Long wardId;

    @TableField(exist = false)
    private String wardStatus;

    @TableField(exist = false)
    private String wardLocation;

    @TableField(exist = false)
    private BigDecimal wardCost;

    public List<MedicalRecord> getRecordByPatientId(Long patientId) {
        return List.of();
    }

    public List<MedicalRecord> getRecordByPatientName(String patientName) {
        return List.of();
    }
}
