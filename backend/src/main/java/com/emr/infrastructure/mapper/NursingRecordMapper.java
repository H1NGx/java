package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.NursingRecord;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 护理记录 Mapper 接口
 *
 * 负责护理记录（nursing_records）表的数据访问操作，记录护士对住院患者的每次护理行为。
 * 支持按住院记录、护士ID等维度查询护理历史，以及按患者或护士账号注销时级联删除。
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：NursingRecord
 * 主要关联表：nurses（护士）、patients（患者）、admission_records（住院记录）
 */
@Mapper
public interface NursingRecordMapper extends BaseMapper<NursingRecord> {

    /**
     * 根据住院记录ID查询该次住院的所有护理记录（按护理时间降序）
     *
     * 关联查询护士姓名和患者姓名，用于住院详情页面的护理历史列表。
     *
     * 对应的 SQL：SELECT nr.*, n.name AS nurse_name, p.name AS patient_name FROM nursing_records nr LEFT JOIN nurses n... LEFT JOIN patients p... WHERE nr.admission_id = #{admissionId} ORDER BY nr.care_time DESC
     *
     * @param admissionId 住院记录唯一标识ID
     * @return 该次住院的所有护理记录列表，按护理时间降序排列
     */
    @Select("SELECT nr.*, n.name AS nurse_name, p.name AS patient_name " +
            "FROM nursing_records nr " +
            "LEFT JOIN nurses n ON nr.nurse_id = n.nurse_id " +
            "LEFT JOIN patients p ON nr.patient_id = p.patient_id " +
            "WHERE nr.admission_id = #{admissionId} ORDER BY nr.care_time DESC")
    List<NursingRecord> getByAdmissionId(@Param("admissionId") Long admissionId);

    /**
     * 根据护士ID查询该护士的所有护理记录（按护理时间降序）
     *
     * 用于护士端查看自己的护理工作历史。
     *
     * 对应的 SQL：SELECT nr.*, n.name AS nurse_name, p.name AS patient_name FROM nursing_records nr LEFT JOIN nurses n... LEFT JOIN patients p... WHERE nr.nurse_id = #{nurseId} ORDER BY nr.care_time DESC
     *
     * @param nurseId 护士唯一标识ID
     * @return 该护士的所有护理记录列表，按护理时间降序排列
     */
    @Select("SELECT nr.*, n.name AS nurse_name, p.name AS patient_name " +
            "FROM nursing_records nr " +
            "LEFT JOIN nurses n ON nr.nurse_id = n.nurse_id " +
            "LEFT JOIN patients p ON nr.patient_id = p.patient_id " +
            "WHERE nr.nurse_id = #{nurseId} ORDER BY nr.care_time DESC")
    List<NursingRecord> getByNurseId(@Param("nurseId") Long nurseId);

    /**
     * 删除指定患者的所有护理记录（物理删除，用于患者账户注销时的数据清理）
     *
     * 对应的 SQL：DELETE FROM nursing_records WHERE patient_id = #{patientId}
     *
     * @param patientId 患者唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE FROM nursing_records WHERE patient_id = #{patientId}")
    int deleteByPatientId(@Param("patientId") Long patientId);

    /**
     * 删除指定护士的所有护理记录（物理删除，用于护士账户注销时的数据清理）
     *
     * 对应的 SQL：DELETE FROM nursing_records WHERE nurse_id = #{nurseId}
     *
     * @param nurseId 护士唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE FROM nursing_records WHERE nurse_id = #{nurseId}")
    int deleteByNurseId(@Param("nurseId") Long nurseId);
}
