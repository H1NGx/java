package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.AdmissionNurseRelation;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface AdmissionNurseRelationMapper extends BaseMapper<AdmissionNurseRelation> {

    @Select("SELECT nurse_id FROM admission_nurse_relations WHERE admission_id = #{admissionId} AND status = '在护'")
    List<Long> getActiveNurseIdsByAdmissionId(@Param("admissionId") Long admissionId);

    @Select("SELECT COUNT(1) FROM admission_nurse_relations WHERE admission_id = #{admissionId} AND nurse_id = #{nurseId}")
    int countByAdmissionAndNurse(@Param("admissionId") Long admissionId, @Param("nurseId") Long nurseId);

    @Update("UPDATE admission_nurse_relations SET status = #{status} WHERE admission_id = #{admissionId}")
    int updateStatusByAdmissionId(@Param("admissionId") Long admissionId, @Param("status") String status);

    @Delete("DELETE r FROM admission_nurse_relations r " +
            "JOIN admission_records ar ON ar.admission_id = r.admission_id " +
            "WHERE ar.patient_id = #{patientId}")
    int deleteByPatientId(@Param("patientId") Long patientId);

    @Delete("DELETE FROM admission_nurse_relations WHERE nurse_id = #{nurseId}")
    int deleteByNurseId(@Param("nurseId") Long nurseId);
}
