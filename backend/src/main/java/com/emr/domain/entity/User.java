package com.emr.domain.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * 用户基类
 * <p>
 * 定义系统中所有人员角色（医生、患者、护士）的通用属性。
 * 提供基础的用户信息获取、创建和更新方法。
 * (文档 图39)
 * <p>
 * 核心属性: id, name, age, gender, contact, idCard
 * <p>
 * 业务方法: getUserBaseInfo（获取基本信息）, createUser（创建用户）,
 *           updateUserInfo（更新用户信息）
 * <p>
 * 注意: 此类不再作为 MyBatis Plus 实体映射。
 * Doctor 和 Patient 已内联所有 User 字段并分别映射到 doctors / patients 表。
 * 该类仅作为领域层的抽象基类，用于复用通用属性和行为。
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    /**
     * 用户唯一标识ID
     */
    private Long id;

    /**
     * 用户姓名
     */
    private String name;

    /**
     * 用户年龄
     */
    private Integer age;

    /**
     * 用户性别（男/女）
     */
    private String gender;

    /**
     * 用户联系电话
     */
    private String contact;

    /**
     * 身份证号码，唯一标识用户身份
     */
    private String idCard;

    /**
     * 获取用户基本信息
     * <p>
     * 返回当前用户对象的引用，提供基础信息访问。
     *
     * @return 当前 User 对象
     */
    public User getUserBaseInfo() {
        return this;
    }

    /**
     * 创建新用户
     * <p>
     * 领域方法，实际创建逻辑由 Service 层完成。
     *
     * @param user 待创建的用户对象
     * @return 创建后的用户对象（领域层直接返回入参，业务逻辑在 Service 中实现）
     */
    public User createUser(User user) {
        return user;
    }

    /**
     * 更新用户信息
     * <p>
     * 用传入对象的非空属性覆盖当前对象的属性，实现部分更新。
     * 只更新传入对象中有实际值的字段（非 null 检查）。
     *
     * @param updatedInfo 包含更新信息的用户对象，空字段不覆盖原值
     */
    public void updateUserInfo(User updatedInfo) {
        if (updatedInfo.getName() != null) this.name = updatedInfo.getName();
        if (updatedInfo.getAge() != null) this.age = updatedInfo.getAge();
        if (updatedInfo.getGender() != null) this.gender = updatedInfo.getGender();
        if (updatedInfo.getContact() != null) this.contact = updatedInfo.getContact();
        if (updatedInfo.getIdCard() != null) this.idCard = updatedInfo.getIdCard();
    }
}
