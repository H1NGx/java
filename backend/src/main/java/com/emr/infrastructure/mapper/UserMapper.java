package com.emr.infrastructure.mapper;

/**
 * 用户通用 Mapper 接口（抽象层）
 *
 * UML 中 User 是 Patient（患者）、Doctor（医生）、Nurse（护士）等角色的公共父类，
 * 不对应数据库中的实际表。该接口的设计目的是在代码结构上对应 DataQueryInterface/User 的映射关系，
 * 提供一个统一的用户概念入口。
 *
 * 注意：
 * 1. 该接口不能继承 BaseMapper，因为不存在名为 "user" 的数据库表，
 *    如果继承 BaseMapper，MyBatis Plus 会尝试访问不存在的 user 表而导致运行时错误。
 * 2. 具体的数据库操作必须通过各自角色的专用 Mapper 完成：
 *    - PatientAccountMapper（患者账号 -> p_account 表）
 *    - DoctorAccountMapper（医生账号 -> d_account 表）
 *    - NurseAccountMapper（护士账号 -> n_account 表）
 *    - AdminAccountMapper（管理员账号 -> admin_account 表）
 * 3. 该接口没有定义任何方法，仅作为架构层面的占位接口存在。
 *
 * 对应概念：User（抽象父类，非数据库实体）
 */
public interface UserMapper {
}
