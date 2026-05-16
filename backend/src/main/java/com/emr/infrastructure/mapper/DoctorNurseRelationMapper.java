package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.DoctorNurseRelation;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DoctorNurseRelationMapper extends BaseMapper<DoctorNurseRelation> {

    @Select("SELECT nurse_id FROM doctor_nurse_relations WHERE doctor_id = #{doctorId} ORDER BY nurse_id")
    List<Long> getNurseIdsByDoctorId(@Param("doctorId") Long doctorId);

    @Select("SELECT r.nurse_id FROM doctor_nurse_relations r " +
            "JOIN n_account na ON na.nurse_id = r.nurse_id " +
            "WHERE r.doctor_id = #{doctorId} ORDER BY r.nurse_id")
    List<Long> getActiveNurseIdsByDoctorId(@Param("doctorId") Long doctorId);

    @Select("SELECT COUNT(1) FROM doctor_nurse_relations r " +
            "JOIN n_account na ON na.nurse_id = r.nurse_id " +
            "WHERE r.doctor_id = #{doctorId}")
    int countActiveNursesByDoctorId(@Param("doctorId") Long doctorId);

    @Select("SELECT doctor_id FROM doctor_nurse_relations WHERE nurse_id = #{nurseId} ORDER BY doctor_id")
    List<Long> getDoctorIdsByNurseId(@Param("nurseId") Long nurseId);

    @Select("SELECT COUNT(1) FROM doctor_nurse_relations WHERE doctor_id = #{doctorId} AND nurse_id = #{nurseId}")
    int countByDoctorAndNurse(@Param("doctorId") Long doctorId, @Param("nurseId") Long nurseId);

    @Select("SELECT GROUP_CONCAT(n.name ORDER BY n.nurse_id SEPARATOR '、') " +
            "FROM doctor_nurse_relations r " +
            "JOIN nurses n ON n.nurse_id = r.nurse_id " +
            "WHERE r.doctor_id = #{doctorId}")
    String getNurseNamesByDoctorId(@Param("doctorId") Long doctorId);

    @Select("SELECT GROUP_CONCAT(d.name ORDER BY d.doctor_id SEPARATOR '、') " +
            "FROM doctor_nurse_relations r " +
            "JOIN doctors d ON d.doctor_id = r.doctor_id " +
            "WHERE r.nurse_id = #{nurseId}")
    String getDoctorNamesByNurseId(@Param("nurseId") Long nurseId);

    @Delete("DELETE FROM doctor_nurse_relations WHERE doctor_id = #{doctorId}")
    int deleteByDoctorId(@Param("doctorId") Long doctorId);

    @Delete("DELETE FROM doctor_nurse_relations WHERE nurse_id = #{nurseId}")
    int deleteByNurseId(@Param("nurseId") Long nurseId);
}
