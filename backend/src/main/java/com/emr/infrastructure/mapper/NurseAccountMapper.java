package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.NurseAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 护士账号 Mapper 接口
 *
 * 负责护士账号（n_account）表的数据访问操作，包括按护士ID查询账号、
 * 按用户名查询账号、更新登录状态等。继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：NurseAccount
 * 主要关联表：nurses（护士基本信息）
 */
@Mapper
public interface NurseAccountMapper extends BaseMapper<NurseAccount> {

    /**
     * 根据护士ID查询对应的登录账号信息
     *
     * 该方法是护士登录、个人信息管理功能的核心查询接口。
     *
     * 对应的 SQL：SELECT * FROM n_account WHERE nurse_id = #{nurseId}
     *
     * @param nurseId 护士唯一标识ID
     * @return 护士账号实体（包含用户名、密码、登录状态等），如果未找到则返回 null
     */
    @Select("SELECT * FROM n_account WHERE nurse_id = #{nurseId}")
    NurseAccount getByNurseId(@Param("nurseId") Long nurseId);

    /**
     * 根据用户名查询护士账号（用于登录验证）
     *
     * 在登录流程中通过用户名查找账号，然后校验密码。
     *
     * 对应的 SQL：SELECT * FROM n_account WHERE username = #{username}
     *
     * @param username 登录用户名
     * @return 护士账号实体，如果用户名不存在则返回 null
     */
    @Select("SELECT * FROM n_account WHERE username = #{username}")
    NurseAccount getByUsername(@Param("username") String username);

    /**
     * 更新指定护士的登录状态
     *
     * 用于记录护士的在线/离线状态，通常在登录和登出时调用。
     * 对应的 SQL：UPDATE n_account SET login_status = #{status} WHERE nurse_id = #{nurseId}
     *
     * @param nurseId 护士唯一标识ID
     * @param status  登录状态字符串（如："在线"、"离线"）
     */
    @Update("UPDATE n_account SET login_status = #{status} WHERE nurse_id = #{nurseId}")
    void updateLoginStatus(@Param("nurseId") Long nurseId, @Param("status") String status);
}
