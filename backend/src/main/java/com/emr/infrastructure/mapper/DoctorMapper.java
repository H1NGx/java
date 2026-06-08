package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Doctor;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 医生信息 Mapper 接口
 *
 * 负责医生（doctors）表的数据访问操作，包括按科室查询医生、按ID查询医生详情、
 * 按身份证号统计医生数量等。继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：Doctor
 * 主要关联表：d_account（医生账号）、doctor_nurse_relations（医护关系）、department（科室）
 */
@Mapper
public interface DoctorMapper extends BaseMapper<Doctor> {

    /**
     * 根据科室ID查询该科室下的所有有账号的医生列表
     *
     * 通过 JOIN d_account 表和 doctor_nurse_relations 表确保：
     * 1. 医生拥有账号（已注册）
     * 2. 医生有关联的护士（有协作关系）
     * 使用 DISTINCT 去重，按医生ID升序排列
     *
     * 对应的 SQL：SELECT DISTINCT d.* FROM doctors d JOIN d_account da ... JOIN doctor_nurse_relations r ... WHERE d.department_id = #{departmentId}
     *
     * @param departmentId 科室ID，用于筛选属于该科室的医生
     * @return 符合条件的医生列表，可能为空列表
     */
    @Select("SELECT DISTINCT d.* FROM doctors d " +
            "JOIN d_account da ON da.doctor_id = d.doctor_id " +
            "JOIN doctor_nurse_relations r ON r.doctor_id = d.doctor_id " +
            "JOIN n_account na ON na.nurse_id = r.nurse_id " +
            "WHERE d.department_id = #{departmentId} " +
            "ORDER BY d.doctor_id")
    List<Doctor> getDoctorsByDeptId(@Param("departmentId") Long departmentId);

    /**
     * 根据医生ID查询医生详细信息（含科室名称）
     *
     * 使用 LEFT JOIN 关联科室表，即使科室信息不存在也能返回医生基本信息。
     * 返回结果中通过 department_name 字段携带科室名称。
     *
     * 对应的 SQL：SELECT d.*, dept.name AS department_name FROM doctors d LEFT JOIN department dept ... WHERE d.doctor_id = #{doctorId}
     *
     * @param doctorId 医生唯一标识ID
     * @return 包含科室名称的医生实体，如果未找到则返回 null
     */
    @Select("SELECT d.*, dept.name AS department_name " +
            "FROM doctors d " +
            "LEFT JOIN department dept ON d.department_id = dept.department_id " +
            "WHERE d.doctor_id = #{doctorId}")
    Doctor getByDoctorId(@Param("doctorId") Long doctorId);

    /**
     * 根据身份证号统计医生数量（用于判断身份证号是否已被注册）
     *
     * 对应的 SQL：SELECT COUNT(1) FROM doctors WHERE id_card = #{idCard}
     *
     * @param idCard 身份证号码
     * @return 匹配的医生数量，0表示未注册，大于0表示已存在
     */
    @Select("SELECT COUNT(1) FROM doctors WHERE id_card = #{idCard}")
    int countByIdCard(@Param("idCard") String idCard);
}
