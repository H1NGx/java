package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.DoctorAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 医生账号 Mapper 接口
 *
 * 负责医生账号（d_account）表的数据访问操作，包括按医生ID查询账号、
 * 按用户名查询账号、更新登录状态等。继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：DoctorAccount
 * 主要关联表：doctors（医生基本信息）
 */
@Mapper
public interface DoctorAccountMapper extends BaseMapper<DoctorAccount> {

    /**
     * 根据医生ID查询对应的登录账号信息
     *
     * 该方法是医生登录、个人信息管理功能的核心查询接口。
     *
     * 对应的 SQL：SELECT * FROM d_account WHERE doctor_id = #{doctorId}
     *
     * @param doctorId 医生唯一标识ID
     * @return 医生账号实体（包含用户名、密码、登录状态等），如果未找到则返回 null
     */
    @Select("SELECT * FROM d_account WHERE doctor_id = #{doctorId}")
    DoctorAccount getByDoctorId(@Param("doctorId") Long doctorId);

    /**
     * 根据用户名查询医生账号（用于登录验证）
     *
     * 在登录流程中通过用户名查找账号，然后校验密码。
     *
     * 对应的 SQL：SELECT * FROM d_account WHERE username = #{username}
     *
     * @param username 登录用户名
     * @return 医生账号实体，如果用户名不存在则返回 null
     */
    @Select("SELECT * FROM d_account WHERE username = #{username}")
    DoctorAccount getByUsername(@Param("username") String username);

    /**
     * 更新指定医生的登录状态
     *
     * 用于记录医生的在线/离线状态，通常在登录和登出时调用。
     * 对应的 SQL：UPDATE d_account SET login_status = #{status} WHERE doctor_id = #{doctorId}
     *
     * @param doctorId 医生唯一标识ID
     * @param status   登录状态字符串（如："在线"、"离线"）
     */
    @Update("UPDATE d_account SET login_status = #{status} WHERE doctor_id = #{doctorId}")
    void updateLoginStatus(@Param("doctorId") Long doctorId, @Param("status") String status);
}
