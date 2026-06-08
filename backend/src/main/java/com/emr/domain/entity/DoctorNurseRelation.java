package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 医生-护士协作关系实体类
 * <p>
 * 对应数据库表 doctor_nurse_relations，记录医生和护士之间的工作协作关系。
 * 这是多对多关系的中间表：一个医生可以协作多名护士，一名护士也可以协作多位医生。
 * 用于确定护士可以协助哪些医生进行报到登记、取药发药等操作。
 * <p>
 * 核心属性: relationId（主键）, doctorId（医生ID）, nurseId（护士ID）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("doctor_nurse_relations")
public class DoctorNurseRelation {

    /**
     * 关系记录主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long relationId;

    /**
     * 医生ID，关联 doctors 表
     */
    @TableField("doctor_id")
    private Long doctorId;

    /**
     * 护士ID，关联 nurses 表
     */
    @TableField("nurse_id")
    private Long nurseId;
}
