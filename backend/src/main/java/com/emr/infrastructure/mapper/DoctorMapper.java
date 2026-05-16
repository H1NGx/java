package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Doctor;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DoctorMapper extends BaseMapper<Doctor> {

    @Select("SELECT DISTINCT d.* FROM doctors d " +
            "JOIN d_account da ON da.doctor_id = d.doctor_id " +
            "JOIN doctor_nurse_relations r ON r.doctor_id = d.doctor_id " +
            "JOIN n_account na ON na.nurse_id = r.nurse_id " +
            "WHERE d.department_id = #{departmentId} " +
            "ORDER BY d.doctor_id")
    List<Doctor> getDoctorsByDeptId(@Param("departmentId") Long departmentId);

    @Select("SELECT d.*, dept.name AS department_name " +
            "FROM doctors d " +
            "LEFT JOIN department dept ON d.department_id = dept.department_id " +
            "WHERE d.doctor_id = #{doctorId}")
    Doctor getByDoctorId(@Param("doctorId") Long doctorId);

    @Select("SELECT COUNT(1) FROM doctors WHERE id_card = #{idCard}")
    int countByIdCard(@Param("idCard") String idCard);
}
