package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.PatientAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PatientAccountMapper extends BaseMapper<PatientAccount> {

    @Select("SELECT * FROM p_account WHERE patient_id = #{patientId}")
    PatientAccount getByPatientId(@Param("patientId") Long patientId);

    @Select("SELECT * FROM p_account WHERE username = #{username}")
    PatientAccount getByUsername(@Param("username") String username);

    @Update("UPDATE p_account SET login_status = #{status} WHERE patient_id = #{patientId}")
    void updateLoginStatus(@Param("patientId") Long patientId, @Param("status") String status);
}
