package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.AdmissionRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 住院记录 Mapper 接口
 *
 * 负责住院记录（admission_records）表的数据访问操作，管理患者的住院全生命周期：
 * 入院 -> 在院治疗 -> 出院。支持按患者、医生、护士多种维度查询住院信息。
 * 包含复杂的子查询逻辑来获取责任医生和护理护士名单。
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：AdmissionRecord
 * 主要关联表：patients（患者）、wards（病房）、doctors（医生）、
 *            medical_records（病历）、appointments（预约）、
 *            admission_nurse_relations（住院护士关系）、doctor_nurse_relations（医护关系）
 */
@Mapper
public interface AdmissionRecordMapper extends BaseMapper<AdmissionRecord> {

    /**
     * 根据患者ID查询该患者的所有住院记录（按入院日期降序）
     *
     * 包含病房类型和病房位置信息，用于患者端"住院记录"列表。
     *
     * 对应的 SQL：SELECT ar.*, w.type, w.location FROM admission_records ar LEFT JOIN wards w ON ar.ward_id = w.ward_id WHERE ar.patient_id = #{patientId} ORDER BY ar.admission_date DESC
     *
     * @param patientId 患者唯一标识ID
     * @return 该患者的所有住院记录列表，按入院日期降序排列
     */
    @Select("SELECT ar.*, w.type AS ward_type, w.location AS ward_location " +
            "FROM admission_records ar " +
            "LEFT JOIN wards w ON ar.ward_id = w.ward_id " +
            "WHERE ar.patient_id = #{patientId} ORDER BY ar.admission_date DESC")
    List<AdmissionRecord> getAdmissionByPatientId(@Param("patientId") Long patientId);

    /**
     * 根据医生ID查询其当前负责的活跃住院患者列表（未出院）
     *
     * 使用推导子查询确定责任医生：
     * 1. 优先从最新病历记录获取医生ID
     * 2. 如果病历不存在，则从原始预约获取医生ID
     * 仅返回 discharge_date IS NULL 且状态为"住院中"或"ADMITTED"的活跃住院记录。
     * 用于医生端"我的住院患者"列表。
     *
     * 对应的 SQL：SELECT active.*, p.name, w.type, w.location, d.name FROM (子查询：推导 care_doctor_id) active LEFT JOIN patients p... LEFT JOIN wards w... LEFT JOIN doctors d... WHERE active.care_doctor_id = #{doctorId}
     *
     * @param doctorId 医生唯一标识ID
     * @return 该医生负责的活跃住院患者列表
     */
    @Select("SELECT active.admission_id, active.patient_id, active.ward_id, active.appointment_id, " +
            "active.admission_date, active.discharge_date, active.admission_reason, active.status, " +
            "p.name AS patient_name, w.type AS ward_type, w.location AS ward_location, d.name AS doctor_name " +
            "FROM ( " +
            "  SELECT ar.*, COALESCE( " +
            "    (SELECT mr.doctor_id FROM medical_records mr WHERE mr.admission_id = ar.admission_id ORDER BY mr.record_date DESC LIMIT 1), " +
            "    (SELECT a.doctor_id FROM appointments a WHERE a.appointment_id = ar.appointment_id) " +
            "  ) AS care_doctor_id " +
            "  FROM admission_records ar " +
            "  WHERE ar.discharge_date IS NULL AND ar.status IN ('住院中', 'ADMITTED') " +
            ") active " +
            "LEFT JOIN patients p ON active.patient_id = p.patient_id " +
            "LEFT JOIN wards w ON active.ward_id = w.ward_id " +
            "LEFT JOIN doctors d ON active.care_doctor_id = d.doctor_id " +
            "WHERE active.care_doctor_id = #{doctorId} " +
            "ORDER BY active.admission_date DESC")
    List<AdmissionRecord> getActiveAdmissionsByDoctorId(@Param("doctorId") Long doctorId);

    /**
     * 根据护士ID查询其当前可护理的活跃住院患者列表（未出院）
     *
     * 通过双路径判断护士权限：
     * 1. 护士直接通过 admission_nurse_relations 表关联到该次住院（状态为"在护"）
     * 2. 护士通过 doctor_nurse_relations 表关联到责任医生
     * 同时通过 GROUP_CONCAT 聚合该次住院的护理护士姓名列表。
     * 用于护士端"我的住院患者"列表。
     *
     * 对应的 SQL：SELECT active.*, p.name, w.type, w.location, d.name, active.nurse_names FROM (子查询) active LEFT JOIN ... WHERE EXISTS (护士直接关联) OR EXISTS (通过医生关联)
     *
     * @param nurseId 护士唯一标识ID
     * @return 该护士可护理的活跃住院患者列表
     */
    @Select("SELECT active.admission_id, active.patient_id, active.ward_id, active.appointment_id, " +
            "active.admission_date, active.discharge_date, active.admission_reason, active.status, " +
            "p.name AS patient_name, w.type AS ward_type, w.location AS ward_location, " +
            "d.name AS doctor_name, active.nurse_names AS nurse_names " +
            "FROM ( " +
            "  SELECT ar.*, COALESCE( " +
            "    (SELECT mr.doctor_id FROM medical_records mr WHERE mr.admission_id = ar.admission_id ORDER BY mr.record_date DESC LIMIT 1), " +
            "    (SELECT a.doctor_id FROM appointments a WHERE a.appointment_id = ar.appointment_id) " +
            "  ) AS care_doctor_id, " +
            "  (SELECT GROUP_CONCAT(DISTINCT n.name ORDER BY n.nurse_id SEPARATOR '、') " +
            "   FROM admission_nurse_relations anr " +
            "   JOIN nurses n ON n.nurse_id = anr.nurse_id " +
            "   WHERE anr.admission_id = ar.admission_id AND anr.status = '在护') AS nurse_names " +
            "  FROM admission_records ar " +
            "  WHERE ar.discharge_date IS NULL AND ar.status IN ('住院中', 'ADMITTED') " +
            ") active " +
            "LEFT JOIN patients p ON active.patient_id = p.patient_id " +
            "LEFT JOIN wards w ON active.ward_id = w.ward_id " +
            "LEFT JOIN doctors d ON active.care_doctor_id = d.doctor_id " +
            "WHERE EXISTS ( " +
            "  SELECT 1 FROM admission_nurse_relations anr " +
            "  WHERE anr.admission_id = active.admission_id AND anr.nurse_id = #{nurseId} AND anr.status = '在护' " +
            ") OR EXISTS ( " +
            "  SELECT 1 FROM doctor_nurse_relations dnr " +
            "  WHERE dnr.doctor_id = active.care_doctor_id AND dnr.nurse_id = #{nurseId} " +
            ") " +
            "ORDER BY active.admission_date DESC")
    List<AdmissionRecord> getActiveAdmissionsByNurseId(@Param("nurseId") Long nurseId);

    /**
     * 根据护士ID、住院状态和入院日期查询住院记录（支持多条件筛选）
     *
     * 这是护士端的通用住院查询接口，支持按状态和日期筛选。
     * 通过 GROUP BY 聚合护士姓名列表。
     * 当 status 为 NULL 或空字符串时不限制状态；当 admissionDate 为 NULL 或空字符串时不限制日期。
     * 排序规则：住院中优先排在前面，然后按入院日期降序。
     *
     * 对应的 SQL：SELECT ar.*, p.name, w.type, w.location, d.name, (子查询聚合护士名) FROM admission_records ar LEFT JOIN ... WHERE (...) AND (...) GROUP BY ... ORDER BY CASE ar.status ...
     *
     * @param nurseId       护士唯一标识ID
     * @param status        住院状态筛选条件（可为 null 表示不限）
     * @param admissionDate 入院日期筛选条件（可为 null 或空字符串表示不限）
     * @return 符合条件的住院记录列表
     */
    @Select("SELECT ar.admission_id, ar.patient_id, ar.ward_id, ar.appointment_id, " +
            "ar.admission_date, ar.discharge_date, ar.admission_reason, ar.status, " +
            "p.name AS patient_name, w.type AS ward_type, w.location AS ward_location, " +
            "d.name AS doctor_name, " +
            "(SELECT GROUP_CONCAT(DISTINCT n.name ORDER BY n.nurse_id SEPARATOR '、') " +
            " FROM admission_nurse_relations anr " +
            " JOIN nurses n ON n.nurse_id = anr.nurse_id " +
            " WHERE anr.admission_id = ar.admission_id) AS nurse_names " +
            "FROM admission_records ar " +
            "LEFT JOIN appointments a ON a.appointment_id = ar.appointment_id " +
            "LEFT JOIN medical_records mr ON mr.admission_id = ar.admission_id " +
            "LEFT JOIN patients p ON ar.patient_id = p.patient_id " +
            "LEFT JOIN wards w ON ar.ward_id = w.ward_id " +
            "LEFT JOIN doctors d ON d.doctor_id = COALESCE(mr.doctor_id, a.doctor_id) " +
            "WHERE (EXISTS (SELECT 1 FROM admission_nurse_relations anr " +
            "               WHERE anr.admission_id = ar.admission_id AND anr.nurse_id = #{nurseId}) " +
            "       OR EXISTS (SELECT 1 FROM doctor_nurse_relations dnr " +
            "                  WHERE dnr.doctor_id = COALESCE(mr.doctor_id, a.doctor_id) AND dnr.nurse_id = #{nurseId})) " +
            "AND (#{status} IS NULL OR #{status} = '' OR ar.status = #{status}) " +
            "AND (#{admissionDate} IS NULL OR #{admissionDate} = '' OR DATE(ar.admission_date) = #{admissionDate}) " +
            "GROUP BY ar.admission_id, ar.patient_id, ar.ward_id, ar.appointment_id, " +
            "ar.admission_date, ar.discharge_date, ar.admission_reason, ar.status, " +
            "p.name, w.type, w.location, d.name " +
            "ORDER BY CASE ar.status WHEN '住院中' THEN 0 ELSE 1 END, ar.admission_date DESC")
    List<AdmissionRecord> getAdmissionsByNurseId(@Param("nurseId") Long nurseId,
                                                  @Param("status") String status,
                                                  @Param("admissionDate") String admissionDate);

    /**
     * 根据住院记录ID查询住院详情
     *
     * 包含患者姓名、病房类型和位置信息，用于住院详情页面。
     *
     * 对应的 SQL：SELECT ar.*, p.name, w.type, w.location FROM admission_records ar LEFT JOIN patients p... LEFT JOIN wards w... WHERE ar.admission_id = #{admissionId}
     *
     * @param admissionId 住院记录唯一标识ID
     * @return 住院详情实体，如果未找到则返回 null
     */
    @Select("SELECT ar.*, p.name AS patient_name, w.type AS ward_type, " +
            "w.location AS ward_location " +
            "FROM admission_records ar " +
            "LEFT JOIN patients p ON ar.patient_id = p.patient_id " +
            "LEFT JOIN wards w ON ar.ward_id = w.ward_id " +
            "WHERE ar.admission_id = #{admissionId}")
    AdmissionRecord getAdmissionDetailById(@Param("admissionId") Long admissionId);

    /**
     * 更新住院记录的出院日期和状态（灵活出院更新）
     *
     * 对应的 SQL：UPDATE admission_records SET discharge_date = #{dischargeDate}, status = #{status} WHERE admission_id = #{admissionId}
     *
     * @param admissionId   住院记录唯一标识ID
     * @param dischargeDate 出院日期时间
     * @param status        新状态字符串
     * @return 被更新的记录数量
     */
    @Update("UPDATE admission_records SET discharge_date = #{dischargeDate}, status = #{status} " +
            "WHERE admission_id = #{admissionId}")
    int updateDischarge(@Param("admissionId") Long admissionId,
                        @Param("dischargeDate") LocalDateTime dischargeDate,
                        @Param("status") String status);

    /**
     * 完成出院操作：设置出院日期并将状态置为"已出院"
     *
     * 这是标准的出院流程方法，状态固定为"已出院"。
     * 对应的 SQL：UPDATE admission_records SET discharge_date = #{dischargeDate}, status = '已出院' WHERE admission_id = #{admissionId}
     *
     * @param admissionId   住院记录唯一标识ID
     * @param dischargeDate 出院日期时间
     */
    @Update("UPDATE admission_records SET discharge_date = #{dischargeDate}, status = '已出院' " +
            "WHERE admission_id = #{admissionId}")
    void completeDischarge(@Param("admissionId") Long admissionId,
                           @Param("dischargeDate") LocalDateTime dischargeDate);

    /**
     * 将指定预约关联的住院记录的 appointment_id 字段置为 NULL
     *
     * 用于预约取消时解除住院记录与预约的关联。
     * 对应的 SQL：UPDATE admission_records SET appointment_id = NULL WHERE appointment_id = #{appointmentId}
     *
     * @param appointmentId 预约唯一标识ID
     * @return 被更新的记录数量
     */
    @Update("UPDATE admission_records SET appointment_id = NULL WHERE appointment_id = #{appointmentId}")
    int clearAppointmentId(@Param("appointmentId") Long appointmentId);
}
