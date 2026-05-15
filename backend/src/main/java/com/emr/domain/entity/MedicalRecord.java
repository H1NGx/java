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
 * 医疗记录 (文档 图40: MedicalRecord)
 * 属性: recordId, patientId, doctorId, recordDate, diagnosis,
 *       treatmentPlan, prescriptionContent, admissionId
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

    @TableField("record_date")
    private LocalDateTime recordDate;

    private String diagnosis;

    @TableField("treatment_plan")
    private String treatmentPlan;

    @TableField("prescription_content")
    private String prescriptionContent;

    @TableField("admission_id")
    private Long admissionId;

    public List<MedicalRecord> getRecordByPatientId(Long patientId) {
        return List.of();
    }

    public List<MedicalRecord> getRecordByPatientName(String patientName) {
        return List.of();
    }
}
