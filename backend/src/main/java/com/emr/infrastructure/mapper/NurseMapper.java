package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Nurse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface NurseMapper extends BaseMapper<Nurse> {

    @Select("SELECT n.*, dept.name AS department_name " +
            "FROM nurses n " +
            "LEFT JOIN department dept ON n.department_id = dept.department_id " +
            "WHERE n.nurse_id = #{nurseId}")
    Nurse getByNurseId(@Param("nurseId") Long nurseId);

    @Select("SELECT * FROM nurses WHERE department_id = #{departmentId}")
    List<Nurse> getNursesByDepartmentId(@Param("departmentId") Long departmentId);

    @Select("SELECT COUNT(1) FROM nurses WHERE id_card = #{idCard}")
    int countByIdCard(@Param("idCard") String idCard);

    @Select("SELECT n.* FROM nurses n " +
            "JOIN doctor_nurse_relations r ON r.nurse_id = n.nurse_id " +
            "WHERE r.doctor_id = #{doctorId} ORDER BY n.nurse_id")
    List<Nurse> getNursesByDoctorId(@Param("doctorId") Long doctorId);
}
