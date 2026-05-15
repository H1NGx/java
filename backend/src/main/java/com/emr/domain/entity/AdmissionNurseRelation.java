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
@TableName("admission_nurse_relations")
public class AdmissionNurseRelation {
    @TableId(type = IdType.AUTO)
    private Long relationId;

    @TableField("admission_id")
    private Long admissionId;

    @TableField("nurse_id")
    private Long nurseId;

    @TableField("assigned_at")
    private LocalDateTime assignedAt;

    private String status;
}
