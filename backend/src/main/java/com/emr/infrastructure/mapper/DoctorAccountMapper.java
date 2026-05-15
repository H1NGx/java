package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.DoctorAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface DoctorAccountMapper extends BaseMapper<DoctorAccount> {

    @Select("SELECT * FROM d_account WHERE doctor_id = #{doctorId}")
    DoctorAccount getByDoctorId(@Param("doctorId") Long doctorId);

    @Select("SELECT * FROM d_account WHERE username = #{username}")
    DoctorAccount getByUsername(@Param("username") String username);

    @Update("UPDATE d_account SET login_status = #{status} WHERE doctor_id = #{doctorId}")
    void updateLoginStatus(@Param("doctorId") Long doctorId, @Param("status") String status);
}
