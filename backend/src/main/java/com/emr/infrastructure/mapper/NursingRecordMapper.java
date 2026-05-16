package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.NursingRecord;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface NursingRecordMapper extends BaseMapper<NursingRecord> {

    @Select("SELECT nr.*, n.name AS nurse_name, p.name AS patient_name " +
            "FROM nursing_records nr " +
            "LEFT JOIN nurses n ON nr.nurse_id = n.nurse_id " +
            "LEFT JOIN patients p ON nr.patient_id = p.patient_id " +
            "WHERE nr.admission_id = #{admissionId} ORDER BY nr.care_time DESC")
    List<NursingRecord> getByAdmissionId(@Param("admissionId") Long admissionId);

    @Select("SELECT nr.*, n.name AS nurse_name, p.name AS patient_name " +
            "FROM nursing_records nr " +
            "LEFT JOIN nurses n ON nr.nurse_id = n.nurse_id " +
            "LEFT JOIN patients p ON nr.patient_id = p.patient_id " +
            "WHERE nr.nurse_id = #{nurseId} ORDER BY nr.care_time DESC")
    List<NursingRecord> getByNurseId(@Param("nurseId") Long nurseId);

    @Delete("DELETE FROM nursing_records WHERE patient_id = #{patientId}")
    int deleteByPatientId(@Param("patientId") Long patientId);

    @Delete("DELETE FROM nursing_records WHERE nurse_id = #{nurseId}")
    int deleteByNurseId(@Param("nurseId") Long nurseId);
}
