package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.AdmissionNurseRelation;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 住院-护士关系 Mapper 接口
 *
 * 负责住院-护士关系（admission_nurse_relations）表的数据访问操作。
 * 管理每次住院记录与护理护士之间的多对多分配关系，是护士护理权限判断的核心依赖。
 * 每位住院患者可分配多名护士进行护理，每名护士可护理多名住院患者。
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：AdmissionNurseRelation
 * 操作表：admission_nurse_relations（住院护士关系表）
 * 主要关联表：admission_records（住院记录）、nurses（护士）
 */
@Mapper
public interface AdmissionNurseRelationMapper extends BaseMapper<AdmissionNurseRelation> {

    /**
     * 查询某次住院记录下所有当前在护的护士ID列表
     *
     * 仅返回状态为"在护"的护士，表示该护士当前正在为该患者提供护理服务。
     *
     * 对应的 SQL：SELECT nurse_id FROM admission_nurse_relations WHERE admission_id = #{admissionId} AND status = '在护'
     *
     * @param admissionId 住院记录唯一标识ID
     * @return 该次住院当前在护的护士ID列表
     */
    @Select("SELECT nurse_id FROM admission_nurse_relations WHERE admission_id = #{admissionId} AND status = '在护'")
    List<Long> getActiveNurseIdsByAdmissionId(@Param("admissionId") Long admissionId);

    /**
     * 判断指定的住院记录和护士之间是否存在护理关系
     *
     * 返回大于0表示存在关系（不区分状态），用于权限校验和重复分配检查。
     *
     * 对应的 SQL：SELECT COUNT(1) FROM admission_nurse_relations WHERE admission_id = #{admissionId} AND nurse_id = #{nurseId}
     *
     * @param admissionId 住院记录唯一标识ID
     * @param nurseId     护士唯一标识ID
     * @return 匹配的关系数量（0或1或更多）
     */
    @Select("SELECT COUNT(1) FROM admission_nurse_relations WHERE admission_id = #{admissionId} AND nurse_id = #{nurseId}")
    int countByAdmissionAndNurse(@Param("admissionId") Long admissionId, @Param("nurseId") Long nurseId);

    /**
     * 批量更新某次住院记录下所有护理关系的状态
     *
     * 通常在患者出院时调用，将所有护理关系状态统一修改（如从"在护"改为"已离护"）。
     * 对应的 SQL：UPDATE admission_nurse_relations SET status = #{status} WHERE admission_id = #{admissionId}
     *
     * @param admissionId 住院记录唯一标识ID
     * @param status      新状态字符串（如："在护"、"已离护"）
     * @return 被更新的记录数量
     */
    @Update("UPDATE admission_nurse_relations SET status = #{status} WHERE admission_id = #{admissionId}")
    int updateStatusByAdmissionId(@Param("admissionId") Long admissionId, @Param("status") String status);

    /**
     * 删除指定患者的所有住院护士关系记录（级联删除，通过住院记录表关联）
     *
     * 用于患者账户注销时的数据清理。通过 JOIN admission_records 表来确认属于该患者的关系。
     * 对应的 SQL：DELETE r FROM admission_nurse_relations r JOIN admission_records ar ON ar.admission_id = r.admission_id WHERE ar.patient_id = #{patientId}
     *
     * @param patientId 患者唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE r FROM admission_nurse_relations r " +
            "JOIN admission_records ar ON ar.admission_id = r.admission_id " +
            "WHERE ar.patient_id = #{patientId}")
    int deleteByPatientId(@Param("patientId") Long patientId);

    /**
     * 删除指定护士的所有住院护士关系记录（用于护士账户注销时的数据清理）
     *
     * 对应的 SQL：DELETE FROM admission_nurse_relations WHERE nurse_id = #{nurseId}
     *
     * @param nurseId 护士唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE FROM admission_nurse_relations WHERE nurse_id = #{nurseId}")
    int deleteByNurseId(@Param("nurseId") Long nurseId);
}
