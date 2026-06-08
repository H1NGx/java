package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 科室实体类
 * <p>
 * 对应数据库表 department，记录医院各个科室的基本信息。
 * 科室是医院的职能单位，医生隶属于某个科室，患者预约时选择科室。
 * (文档 图40: Department)
 * <p>
 * 核心属性: departmentId（主键）, name（科室名称）, location（位置）, contact（联系电话）
 * <p>
 * 业务方法: getDepartmentList（获取科室列表）, getDepartmentById（按ID查询科室）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("department")
public class Department {

    /**
     * 科室主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long departmentId;

    /**
     * 科室名称（如：内科、外科、儿科、妇产科）
     */
    private String name;

    /**
     * 科室位置（如：门诊楼2楼B区）
     */
    private String location;

    /**
     * 科室联系电话
     */
    private String contact;

    /**
     * 获取科室列表
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     * 用于患者预约时选择科室。
     *
     * @return 科室列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<Department> getDepartmentList() {
        return new ArrayList<>();
    }

    /**
     * 按ID查询科室信息
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     *
     * @param id 科室ID
     * @return 科室信息（领域层返回自身，业务逻辑在 Service 中实现）
     */
    public Department getDepartmentById(Long id) {
        return this;
    }
}
