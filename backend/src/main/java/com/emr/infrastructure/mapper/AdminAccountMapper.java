package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.AdminAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface AdminAccountMapper extends BaseMapper<AdminAccount> {

    @Select("SELECT * FROM admin_account WHERE username = #{username}")
    AdminAccount getByUsername(@Param("username") String username);

    @Update("UPDATE admin_account SET login_status = #{status} WHERE account_id = #{accountId}")
    void updateLoginStatus(@Param("accountId") Long accountId, @Param("status") String status);
}
