package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("nurses")
public class Nurse {
    @TableId(type = IdType.AUTO)
    private Long nurseId;

    @TableField("department_id")
    private Long departmentId;

    private String name;
    private Integer age;
    private String gender;
    private String contact;

    @TableField("id_card")
    private String idCard;

    @TableField(exist = false)
    private String departmentName;

    @TableField(exist = false)
    private Long accountId;

    @TableField(exist = false)
    private String username;

    @TableField(exist = false)
    private String loginStatus;

    @TableField(exist = false)
    private List<Long> doctorIds;

    @TableField(exist = false)
    private String doctorNames;
}
