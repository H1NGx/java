package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.DoctorNurseRelation;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 医护关系 Mapper 接口
 *
 * 负责医生-护士协作关系（doctor_nurse_relations）表的数据访问操作。
 * 管理医生和护士的多对多协作关系，是护士权限判断的核心依赖。
 * 提供双向查询：从医生查护士、从护士查医生，以及活跃状态统计等功能。
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：DoctorNurseRelation
 * 操作表：doctor_nurse_relations（医护关系表）
 * 主要关联表：n_account（护士账号，用于判断护士是否在线/活跃）、
 *            doctors（医生）、nurses（护士）
 */
@Mapper
public interface DoctorNurseRelationMapper extends BaseMapper<DoctorNurseRelation> {

    /**
     * 根据医生ID查询所有关联的护士ID列表
     *
     * 返回该医生所有协作护士的ID，不区分护士是否在线。
     *
     * 对应的 SQL：SELECT nurse_id FROM doctor_nurse_relations WHERE doctor_id = #{doctorId} ORDER BY nurse_id
     *
     * @param doctorId 医生唯一标识ID
     * @return 与该医生关联的所有护士ID列表
     */
    @Select("SELECT nurse_id FROM doctor_nurse_relations WHERE doctor_id = #{doctorId} ORDER BY nurse_id")
    List<Long> getNurseIdsByDoctorId(@Param("doctorId") Long doctorId);

    /**
     * 根据医生ID查询所有活跃护士ID列表（有账号可登录的护士）
     *
     * 通过 JOIN n_account 表确保护士拥有登录账号（已注册），排除未注册账号的护士。
     *
     * 对应的 SQL：SELECT r.nurse_id FROM doctor_nurse_relations r JOIN n_account na ON na.nurse_id = r.nurse_id WHERE r.doctor_id = #{doctorId} ORDER BY r.nurse_id
     *
     * @param doctorId 医生唯一标识ID
     * @return 与该医生关联且拥有账号的活跃护士ID列表
     */
    @Select("SELECT r.nurse_id FROM doctor_nurse_relations r " +
            "JOIN n_account na ON na.nurse_id = r.nurse_id " +
            "WHERE r.doctor_id = #{doctorId} ORDER BY r.nurse_id")
    List<Long> getActiveNurseIdsByDoctorId(@Param("doctorId") Long doctorId);

    /**
     * 统计某医生有多少位活跃的协作护士
     *
     * 只统计拥有护士账号的协作护士数量。
     *
     * 对应的 SQL：SELECT COUNT(1) FROM doctor_nurse_relations r JOIN n_account na ON na.nurse_id = r.nurse_id WHERE r.doctor_id = #{doctorId}
     *
     * @param doctorId 医生唯一标识ID
     * @return 活跃协作护士的数量
     */
    @Select("SELECT COUNT(1) FROM doctor_nurse_relations r " +
            "JOIN n_account na ON na.nurse_id = r.nurse_id " +
            "WHERE r.doctor_id = #{doctorId}")
    int countActiveNursesByDoctorId(@Param("doctorId") Long doctorId);

    /**
     * 根据护士ID查询所有关联的医生ID列表
     *
     * 返回该护士所有协作医生的ID，用于护士端权限判断和数据筛选。
     *
     * 对应的 SQL：SELECT doctor_id FROM doctor_nurse_relations WHERE nurse_id = #{nurseId} ORDER BY doctor_id
     *
     * @param nurseId 护士唯一标识ID
     * @return 与该护士关联的所有医生ID列表
     */
    @Select("SELECT doctor_id FROM doctor_nurse_relations WHERE nurse_id = #{nurseId} ORDER BY doctor_id")
    List<Long> getDoctorIdsByNurseId(@Param("nurseId") Long nurseId);

    /**
     * 判断指定的医生和护士之间是否存在协作关系
     *
     * 返回大于0表示存在关系，等于0表示不存在关系。
     * 用于权限校验：只有协作关系中的护士才能处理该医生的患者的处方/住院事务。
     *
     * 对应的 SQL：SELECT COUNT(1) FROM doctor_nurse_relations WHERE doctor_id = #{doctorId} AND nurse_id = #{nurseId}
     *
     * @param doctorId 医生唯一标识ID
     * @param nurseId  护士唯一标识ID
     * @return 匹配的关系数量（0或1）
     */
    @Select("SELECT COUNT(1) FROM doctor_nurse_relations WHERE doctor_id = #{doctorId} AND nurse_id = #{nurseId}")
    int countByDoctorAndNurse(@Param("doctorId") Long doctorId, @Param("nurseId") Long nurseId);

    /**
     * 根据医生ID查询所有协作护士的名称（用顿号连接）
     *
     * 使用 GROUP_CONCAT 聚合函数将多个护士姓名拼接为单个字符串，用中文顿号（、）分隔。
     * 用于前端展示医生的协作护士名单。
     *
     * 对应的 SQL：SELECT GROUP_CONCAT(n.name ORDER BY n.nurse_id SEPARATOR '、') FROM doctor_nurse_relations r JOIN nurses n ON n.nurse_id = r.nurse_id WHERE r.doctor_id = #{doctorId}
     *
     * @param doctorId 医生唯一标识ID
     * @return 用顿号连接的所有协作护士姓名，如"张三、李四、王五"
     */
    @Select("SELECT GROUP_CONCAT(n.name ORDER BY n.nurse_id SEPARATOR '、') " +
            "FROM doctor_nurse_relations r " +
            "JOIN nurses n ON n.nurse_id = r.nurse_id " +
            "WHERE r.doctor_id = #{doctorId}")
    String getNurseNamesByDoctorId(@Param("doctorId") Long doctorId);

    /**
     * 根据护士ID查询所有协作医生的名称（用顿号连接）
     *
     * 使用 GROUP_CONCAT 聚合函数将多个医生姓名拼接为单个字符串，用中文顿号（、）分隔。
     * 用于前端展示护士的协作医生名单。
     *
     * 对应的 SQL：SELECT GROUP_CONCAT(d.name ORDER BY d.doctor_id SEPARATOR '、') FROM doctor_nurse_relations r JOIN doctors d ON d.doctor_id = r.doctor_id WHERE r.nurse_id = #{nurseId}
     *
     * @param nurseId 护士唯一标识ID
     * @return 用顿号连接的所有协作医生姓名，如"张医生、李医生"
     */
    @Select("SELECT GROUP_CONCAT(d.name ORDER BY d.doctor_id SEPARATOR '、') " +
            "FROM doctor_nurse_relations r " +
            "JOIN doctors d ON d.doctor_id = r.doctor_id " +
            "WHERE r.nurse_id = #{nurseId}")
    String getDoctorNamesByNurseId(@Param("nurseId") Long nurseId);

    /**
     * 删除指定医生的所有医护关系记录（用于医生账户注销时的数据清理）
     *
     * 对应的 SQL：DELETE FROM doctor_nurse_relations WHERE doctor_id = #{doctorId}
     *
     * @param doctorId 医生唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE FROM doctor_nurse_relations WHERE doctor_id = #{doctorId}")
    int deleteByDoctorId(@Param("doctorId") Long doctorId);

    /**
     * 删除指定护士的所有医护关系记录（用于护士账户注销时的数据清理）
     *
     * 对应的 SQL：DELETE FROM doctor_nurse_relations WHERE nurse_id = #{nurseId}
     *
     * @param nurseId 护士唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE FROM doctor_nurse_relations WHERE nurse_id = #{nurseId}")
    int deleteByNurseId(@Param("nurseId") Long nurseId);
}
