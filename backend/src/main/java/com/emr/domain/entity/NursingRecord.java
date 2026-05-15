package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("nursing_records")
public class NursingRecord {
    @TableId(type = IdType.AUTO)
    private Long recordId;

    @TableField("admission_id")
    private Long admissionId;

    @TableField("nurse_id")
    private Long nurseId;

    @TableField("patient_id")
    private Long patientId;

    @TableField("care_time")
    private LocalDateTime careTime;

    @TableField("vital_signs")
    private String vitalSigns;

    private String content;

    @TableField(exist = false)
    private String nurseName;

    @TableField(exist = false)
    private String patientName;
}
