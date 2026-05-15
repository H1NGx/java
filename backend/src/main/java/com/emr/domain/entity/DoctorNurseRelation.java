package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("doctor_nurse_relations")
public class DoctorNurseRelation {
    @TableId(type = IdType.AUTO)
    private Long relationId;

    @TableField("doctor_id")
    private Long doctorId;

    @TableField("nurse_id")
    private Long nurseId;
}
