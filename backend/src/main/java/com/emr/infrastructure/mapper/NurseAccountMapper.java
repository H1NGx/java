package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.NurseAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface NurseAccountMapper extends BaseMapper<NurseAccount> {

    @Select("SELECT * FROM n_account WHERE nurse_id = #{nurseId}")
    NurseAccount getByNurseId(@Param("nurseId") Long nurseId);

    @Select("SELECT * FROM n_account WHERE username = #{username}")
    NurseAccount getByUsername(@Param("username") String username);

    @Update("UPDATE n_account SET login_status = #{status} WHERE nurse_id = #{nurseId}")
    void updateLoginStatus(@Param("nurseId") Long nurseId, @Param("status") String status);
}
