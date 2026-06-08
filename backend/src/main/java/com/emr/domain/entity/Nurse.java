package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 护士实体类
 * <p>
 * 对应数据库表 nurses，记录护士的基本信息。
 * 护士在系统中有多项职责：负责患者报到登记、协助取药发药、执行护理记录、
 * 参与住院患者的日常护理。护士通过 DoctorNurseRelation 与医生建立工作协作关系。
 * <p>
 * 核心属性: nurseId（主键）, departmentId（所属科室）, name, age, gender,
 *           contact, idCard
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("nurses")
public class Nurse {

    /**
     * 护士主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long nurseId;

    /**
     * 所属科室ID，关联 department 表
     */
    @TableField("department_id")
    private Long departmentId;

    /**
     * 护士姓名
     */
    private String name;

    /**
     * 护士年龄
     */
    private Integer age;

    /**
     * 护士性别（男/女）
     */
    private String gender;

    /**
     * 护士联系电话
     */
    private String contact;

    /**
     * 身份证号码，唯一标识护士身份
     */
    @TableField("id_card")
    private String idCard;

    // ===== 以下字段为数据库表中不存在的临时展示字段 =====

    /**
     * 科室名称（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private String departmentName;

    /**
     * 关联的账户ID（非数据库字段，用于查询时关联账户信息）
     */
    @TableField(exist = false)
    private Long accountId;

    /**
     * 登录用户名（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private String username;

    /**
     * 登录状态（非数据库字段，如：在线/离线）
     */
    @TableField(exist = false)
    private String loginStatus;

    /**
     * 协作医生的ID列表（非数据库字段，通过 DoctorNurseRelation 关联）
     */
    @TableField(exist = false)
    private List<Long> doctorIds;

    /**
     * 协作医生姓名，逗号分隔多个姓名（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private String doctorNames;
}
