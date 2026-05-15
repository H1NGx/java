package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Doctor;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DoctorMapper extends BaseMapper<Doctor> {

    @Select("SELECT * FROM doctors WHERE department_id = #{departmentId}")
    List<Doctor> getDoctorsByDeptId(@Param("departmentId") Long departmentId);

    @Select("SELECT d.*, dept.name AS department_name " +
            "FROM doctors d " +
            "LEFT JOIN department dept ON d.department_id = dept.department_id " +
            "WHERE d.doctor_id = #{doctorId}")
    Doctor getByDoctorId(@Param("doctorId") Long doctorId);

    @Select("SELECT COUNT(1) FROM doctors WHERE id_card = #{idCard}")
    int countByIdCard(@Param("idCard") String idCard);
}
