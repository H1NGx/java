package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Patient;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PatientMapper extends BaseMapper<Patient> {

    @Select("SELECT * FROM patients WHERE patient_id = #{patientId}")
    Patient getByPatientId(@Param("patientId") Long patientId);

    @Select("SELECT COUNT(1) FROM patients WHERE id_card = #{idCard}")
    int countByIdCard(@Param("idCard") String idCard);
}
