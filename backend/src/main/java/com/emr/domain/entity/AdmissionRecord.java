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
 * 入院记录 (文档 图42: AdmissionRecord)
 * 属性: admissionId, patientId, wardId, admissionDate, dischargeDate, admissionReason
 * 方法: completeDischarge, getAdmissionByPatientId
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("admission_records")
public class AdmissionRecord {
    @TableId(type = IdType.AUTO)
    private Long admissionId;

    @TableField("patient_id")
    private Long patientId;

    @TableField("ward_id")
    private Long wardId;

    @TableField("admission_date")
    private LocalDateTime admissionDate;

    @TableField("discharge_date")
    private LocalDateTime dischargeDate;

    @TableField("admission_reason")
    private String admissionReason;

    private String status;

    public void completeDischarge(Long admissionId, LocalDateTime dischargeDate) {
        this.admissionId = admissionId;
        this.dischargeDate = dischargeDate;
        this.status = "已出院";
    }

    public List<AdmissionRecord> getAdmissionByPatientId(Long patientId) {
        return List.of();
    }
}
