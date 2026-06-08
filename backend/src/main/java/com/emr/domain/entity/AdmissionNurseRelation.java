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
 * 入院-护士关系实体类
 * <p>
 * 对应数据库表 admission_nurse_relations，记录住院患者与负责护士之间的护理分配关系。
 * 一次住院记录可以分配多名护士负责护理，一名护士也可以护理多名患者。
 * 包含分配时间和状态，用于跟踪护士的护理任务分配。
 * <p>
 * 核心属性: relationId（主键）, admissionId（入院记录ID）, nurseId（护士ID）,
 *           assignedAt（分配时间）, status（护理状态：护理中/已完成）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("admission_nurse_relations")
public class AdmissionNurseRelation {

    /**
     * 关系记录主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long relationId;

    /**
     * 入院记录ID，关联 admission_records 表
     */
    @TableField("admission_id")
    private Long admissionId;

    /**
     * 负责护士ID，关联 nurses 表
     */
    @TableField("nurse_id")
    private Long nurseId;

    /**
     * 护士分配时间，记录护士被分配到该患者的时间
     */
    @TableField("assigned_at")
    private LocalDateTime assignedAt;

    /**
     * 护理状态（如：护理中、已完成），标识该护士对该患者的护理是否结束
     */
    private String status;
}
