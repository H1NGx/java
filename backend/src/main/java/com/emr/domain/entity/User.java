package com.emr.domain.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * 用户基类 (文档 图39)
 * 属性: id, name, age, gender, contact, idCard
 * 方法: getUserBaseInfo, createUser, updateUserInfo
 *
 * 注意: 此类不再作为 MyBatis Plus 实体映射。
 * Doctor 和 Patient 已内联所有 User 字段并分别映射到 doctors / patients 表。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {
    private Long id;
    private String name;
    private Integer age;
    private String gender;
    private String contact;
    private String idCard;

    public User getUserBaseInfo() {
        return this;
    }

    public User createUser(User user) {
        return user;
    }

    public void updateUserInfo(User updatedInfo) {
        if (updatedInfo.getName() != null) this.name = updatedInfo.getName();
        if (updatedInfo.getAge() != null) this.age = updatedInfo.getAge();
        if (updatedInfo.getGender() != null) this.gender = updatedInfo.getGender();
        if (updatedInfo.getContact() != null) this.contact = updatedInfo.getContact();
        if (updatedInfo.getIdCard() != null) this.idCard = updatedInfo.getIdCard();
    }
}
