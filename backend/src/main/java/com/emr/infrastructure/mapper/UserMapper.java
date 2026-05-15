package com.emr.infrastructure.mapper;

/**
 * UML 中 User 是 Patient/Doctor 的公共父类，不对应数据库表。
 * 保留该接口是为了在代码结构上对应 DataQueryInterface/User 映射关系，
 * 但不能继承 BaseMapper，避免 MyBatis Plus 访问不存在的 user 表。
 */
public interface UserMapper {
}
