package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.AdminAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 管理员账号 Mapper 接口
 *
 * 负责管理员账号（admin_account）表的数据访问操作，包括按用户名查询账号和更新登录状态。
 * 管理员账号用于系统后台管理，独立于医生、患者、护士的账号体系。
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：AdminAccount
 * 操作表：admin_account（管理员账号表）
 */
@Mapper
public interface AdminAccountMapper extends BaseMapper<AdminAccount> {

    /**
     * 根据用户名查询管理员账号（用于登录验证）
     *
     * 在管理员登录流程中通过用户名查找账号，然后校验密码。
     *
     * 对应的 SQL：SELECT * FROM admin_account WHERE username = #{username}
     *
     * @param username 管理员登录用户名
     * @return 管理员账号实体，如果用户名不存在则返回 null
     */
    @Select("SELECT * FROM admin_account WHERE username = #{username}")
    AdminAccount getByUsername(@Param("username") String username);

    /**
     * 更新指定管理员的登录状态
     *
     * 用于记录管理员的在线/离线状态，通常在登录和登出时调用。
     * 对应的 SQL：UPDATE admin_account SET login_status = #{status} WHERE account_id = #{accountId}
     *
     * @param accountId 管理员账号唯一标识ID
     * @param status    登录状态字符串（如："在线"、"离线"）
     */
    @Update("UPDATE admin_account SET login_status = #{status} WHERE account_id = #{accountId}")
    void updateLoginStatus(@Param("accountId") Long accountId, @Param("status") String status);
}
