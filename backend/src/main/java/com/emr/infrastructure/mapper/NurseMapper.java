package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Nurse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 护士信息 Mapper 接口
 *
 * 负责护士（nurses）表的数据访问操作，包括按护士ID查询详情、按科室查询护士、
 * 按身份证号查重、按医生ID查询关联护士等。继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：Nurse
 * 主要关联表：n_account（护士账号）、department（科室）、
 *            doctor_nurse_relations（医护关系）、nursing_records（护理记录）
 */
@Mapper
public interface NurseMapper extends BaseMapper<Nurse> {

    /**
     * 根据护士ID查询护士详细信息（含科室名称）
     *
     * 使用 LEFT JOIN 关联科室表，即使科室信息不存在也能返回护士基本信息。
     *
     * 对应的 SQL：SELECT n.*, dept.name AS department_name FROM nurses n LEFT JOIN department dept ON n.department_id = dept.department_id WHERE n.nurse_id = #{nurseId}
     *
     * @param nurseId 护士唯一标识ID
     * @return 包含科室名称的护士实体，如果未找到则返回 null
     */
    @Select("SELECT n.*, dept.name AS department_name " +
            "FROM nurses n " +
            "LEFT JOIN department dept ON n.department_id = dept.department_id " +
            "WHERE n.nurse_id = #{nurseId}")
    Nurse getByNurseId(@Param("nurseId") Long nurseId);

    /**
     * 根据科室ID查询该科室下的所有护士
     *
     * 对应的 SQL：SELECT * FROM nurses WHERE department_id = #{departmentId}
     *
     * @param departmentId 科室唯一标识ID
     * @return 该科室下的护士列表
     */
    @Select("SELECT * FROM nurses WHERE department_id = #{departmentId}")
    List<Nurse> getNursesByDepartmentId(@Param("departmentId") Long departmentId);

    /**
     * 根据身份证号统计护士数量（用于判断身份证号是否已被注册）
     *
     * 对应的 SQL：SELECT COUNT(1) FROM nurses WHERE id_card = #{idCard}
     *
     * @param idCard 身份证号码
     * @return 匹配的护士数量，0表示未注册，大于0表示已存在
     */
    @Select("SELECT COUNT(1) FROM nurses WHERE id_card = #{idCard}")
    int countByIdCard(@Param("idCard") String idCard);

    /**
     * 根据医生ID查询与该医生有关联关系的护士列表
     *
     * 通过 doctor_nurse_relations 关系表关联查询，用于医生端查看自己的协作护士。
     *
     * 对应的 SQL：SELECT n.* FROM nurses n JOIN doctor_nurse_relations r ON r.nurse_id = n.nurse_id WHERE r.doctor_id = #{doctorId} ORDER BY n.nurse_id
     *
     * @param doctorId 医生唯一标识ID
     * @return 与该医生关联的护士列表
     */
    @Select("SELECT n.* FROM nurses n " +
            "JOIN doctor_nurse_relations r ON r.nurse_id = n.nurse_id " +
            "WHERE r.doctor_id = #{doctorId} ORDER BY n.nurse_id")
    List<Nurse> getNursesByDoctorId(@Param("doctorId") Long doctorId);
}
