package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 护理记录实体类
 * <p>
 * 对应数据库表 nursing_records，记录护士对住院患者执行的护理操作。
 * 每次护理操作生成一条记录，包含护理时间、生命体征数据和护理内容描述。
 * 是护理工作的重要留痕数据。
 * <p>
 * 核心属性: recordId（主键）, admissionId（关联入院记录）, nurseId（执行护士）,
 *           patientId（被护理患者）, careTime（护理时间）,
 *           vitalSigns（生命体征数据）, content（护理内容）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("nursing_records")
public class NursingRecord {

    /**
     * 护理记录主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long recordId;

    /**
     * 关联的入院记录ID，关联 admission_records 表，标识本次护理属于哪次住院
     */
    @TableField("admission_id")
    private Long admissionId;

    /**
     * 执行护理的护士ID，关联 nurses 表
     */
    @TableField("nurse_id")
    private Long nurseId;

    /**
     * 被护理的患者ID，关联 patients 表
     */
    @TableField("patient_id")
    private Long patientId;

    /**
     * 护理时间，记录护理操作执行的时间
     */
    @TableField("care_time")
    private LocalDateTime careTime;

    /**
     * 生命体征数据（如：体温36.5度、心率80次/分、血压120/80mmHg）
     */
    @TableField("vital_signs")
    private String vitalSigns;

    /**
     * 护理内容描述（如：静脉输液、伤口换药、常规查房等）
     */
    private String content;

    // ===== 以下字段为数据库表中不存在的临时展示字段 =====

    /**
     * 护士姓名（非数据库字段，用于列表展示）
     */
    @TableField(exist = false)
    private String nurseName;

    /**
     * 患者姓名（非数据库字段，用于列表展示）
     */
    @TableField(exist = false)
    private String patientName;
}
