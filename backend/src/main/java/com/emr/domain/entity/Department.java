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
 * 科室 (文档 图40: Department)
 * 属性: departmentId, name, location, contact
 * 方法: getDepartmentList, getDepartmentById
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("department")
public class Department {
    @TableId(type = IdType.AUTO)
    private Long departmentId;
    private String name;
    private String location;
    private String contact;

    public List<Department> getDepartmentList() {
        return new ArrayList<>();
    }

    public Department getDepartmentById(Long id) {
        return this;
    }
}
