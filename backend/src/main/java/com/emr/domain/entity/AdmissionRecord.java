package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 入院记录 (任务书类图 AdmissionRecord)
 * 属性: admissionId, patientId, wardId, appointmentId, admissionDate,
 *       dischargeDate, admissionReason, status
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

    @TableField("appointment_id")
    private Long appointmentId;

    @TableField("admission_date")
    private LocalDateTime admissionDate;

    @TableField("discharge_date")
    private LocalDateTime dischargeDate;

    @TableField("admission_reason")
    private String admissionReason;

    private String status;

    @TableField(exist = false)
    private String patientName;

    @TableField(exist = false)
    private String wardType;

    @TableField(exist = false)
    private String wardLocation;

    @TableField(exist = false)
    private String doctorName;

    @TableField(exist = false)
    private String nurseNames;

    public void completeDischarge(Long admissionId, LocalDateTime dischargeDate) {
        this.admissionId = admissionId;
        this.dischargeDate = dischargeDate;
        this.status = "已出院";
    }

    public List<AdmissionRecord> getAdmissionByPatientId(Long patientId) {
        return List.of();
    }
}
