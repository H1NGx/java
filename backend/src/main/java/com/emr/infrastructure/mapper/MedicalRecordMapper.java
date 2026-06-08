package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.MedicalRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 病历记录 Mapper 接口
 *
 * 负责病历（medical_records）表的数据访问操作，是系统的核心业务 Mapper 之一。
 * 支持按患者、医生、病历ID等多种维度查询病历，每个查询都关联了医生信息、科室信息、
 * 患者信息、住院信息和病房信息，以提供完整的病历视图。
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：MedicalRecord
 * 主要关联表：doctors（医生）、department（科室）、patients（患者）、
 *            admission_records（住院记录）、wards（病房）、appointments（预约）
 */
@Mapper
public interface MedicalRecordMapper extends BaseMapper<MedicalRecord> {

    /**
     * 根据患者ID查询该患者的所有病历记录（按记录日期降序）
     *
     * 关联查询医生姓名、科室名称、患者姓名、病房类型、病房位置、病房费用，
     * 并通过 CASE 表达式计算住院状态：未住院 / 住院中 / 已出院。
     * 用于患者端"我的病历"列表展示。
     *
     * 对应的 SQL：SELECT mr.*, d.name, dept.name, p.name, ar.ward_id, w.type, w.location, w.cost, CASE...END AS ward_status FROM medical_records mr LEFT JOIN doctors d... LEFT JOIN department dept... LEFT JOIN patients p... LEFT JOIN admission_records ar... LEFT JOIN wards w... WHERE mr.patient_id = #{patientId} ORDER BY mr.record_date DESC
     *
     * @param patientId 患者唯一标识ID
     * @return 该患者的所有病历列表，按记录日期降序排列
     */
    @Select("SELECT mr.*, d.name AS doctor_name, dept.name AS department_name, " +
            "p.name AS patient_name, ar.ward_id AS ward_id, w.type AS ward_type, " +
            "w.location AS ward_location, w.cost AS ward_cost, " +
            "CASE WHEN ar.admission_id IS NULL THEN '未住院' " +
            "WHEN ar.discharge_date IS NULL THEN '住院中' ELSE '已出院' END AS ward_status " +
            "FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON d.department_id = dept.department_id " +
            "LEFT JOIN patients p ON mr.patient_id = p.patient_id " +
            "LEFT JOIN admission_records ar ON mr.admission_id = ar.admission_id " +
            "LEFT JOIN wards w ON ar.ward_id = w.ward_id " +
            "WHERE mr.patient_id = #{patientId} ORDER BY mr.record_date DESC")
    List<MedicalRecord> getRecordByPatientId(@Param("patientId") Long patientId);

    /**
     * 根据患者ID和记录日期查询病历（按记录日期降序，支持按日期筛选）
     *
     * 与 getRecordByPatientId 的关联结构相同，但额外增加了日期过滤条件。
     *
     * 对应的 SQL：SELECT mr.*, d.name, dept.name, p.name, ar.ward_id, w.type, w.location, w.cost, CASE...END AS ward_status FROM medical_records mr LEFT JOIN ... WHERE mr.patient_id = #{patientId} AND DATE(mr.record_date) = #{date} ORDER BY mr.record_date DESC
     *
     * @param patientId 患者唯一标识ID
     * @param date      记录日期（格式如 "2025-01-01"）
     * @return 符合条件的病历列表，按记录日期降序排列
     */
    @Select("SELECT mr.*, d.name AS doctor_name, dept.name AS department_name, " +
            "p.name AS patient_name, ar.ward_id AS ward_id, w.type AS ward_type, " +
            "w.location AS ward_location, w.cost AS ward_cost, " +
            "CASE WHEN ar.admission_id IS NULL THEN '未住院' " +
            "WHEN ar.discharge_date IS NULL THEN '住院中' ELSE '已出院' END AS ward_status " +
            "FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON d.department_id = dept.department_id " +
            "LEFT JOIN patients p ON mr.patient_id = p.patient_id " +
            "LEFT JOIN admission_records ar ON mr.admission_id = ar.admission_id " +
            "LEFT JOIN wards w ON ar.ward_id = w.ward_id " +
            "WHERE mr.patient_id = #{patientId} AND DATE(mr.record_date) = #{date} " +
            "ORDER BY mr.record_date DESC")
    List<MedicalRecord> getRecordByPatientIdAndDate(@Param("patientId") Long patientId,
                                                     @Param("date") String date);

    /**
     * 根据患者姓名模糊查询病历（按记录日期降序）
     *
     * 使用 LIKE CONCAT('%', #{patientName}, '%') 进行模糊匹配，支持按患者姓名搜索病历。
     * 适用于跨患者的病历检索场景。
     *
     * 对应的 SQL：SELECT mr.*, d.name, dept.name, p.name FROM medical_records mr LEFT JOIN doctors d... LEFT JOIN department dept... LEFT JOIN patients p... WHERE p.name LIKE CONCAT('%', #{patientName}, '%') ORDER BY mr.record_date DESC
     *
     * @param patientName 患者姓名（支持模糊匹配）
     * @return 匹配患者姓名的病历列表，按记录日期降序排列
     */
    @Select("SELECT mr.*, d.name AS doctor_name, dept.name AS department_name, " +
            "p.name AS patient_name FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON d.department_id = dept.department_id " +
            "LEFT JOIN patients p ON mr.patient_id = p.patient_id " +
            "WHERE p.name LIKE CONCAT('%', #{patientName}, '%') ORDER BY mr.record_date DESC")
    List<MedicalRecord> getRecordByPatientName(@Param("patientName") String patientName);

    /**
     * 根据医生ID查询该医生创建的所有病历记录（按记录日期降序）
     *
     * 关联查询患者信息、住院信息和病房信息，用于医生端"我的患者病历"列表。
     *
     * 对应的 SQL：SELECT mr.*, d.name, dept.name, p.name, ar.ward_id, w.type, w.location, CASE...END AS ward_status FROM medical_records mr LEFT JOIN ... WHERE mr.doctor_id = #{doctorId} ORDER BY mr.record_date DESC
     *
     * @param doctorId 医生唯一标识ID
     * @return 该医生创建的所有病历列表，按记录日期降序排列
     */
    @Select("SELECT mr.*, d.name AS doctor_name, dept.name AS department_name, " +
            "p.name AS patient_name, ar.ward_id AS ward_id, w.type AS ward_type, " +
            "w.location AS ward_location, " +
            "CASE WHEN ar.admission_id IS NULL THEN '未住院' " +
            "WHEN ar.discharge_date IS NULL THEN '住院中' ELSE '已出院' END AS ward_status " +
            "FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON d.department_id = dept.department_id " +
            "LEFT JOIN patients p ON mr.patient_id = p.patient_id " +
            "LEFT JOIN admission_records ar ON mr.admission_id = ar.admission_id " +
            "LEFT JOIN wards w ON ar.ward_id = w.ward_id " +
            "WHERE mr.doctor_id = #{doctorId} ORDER BY mr.record_date DESC")
    List<MedicalRecord> getRecordByDoctorId(@Param("doctorId") Long doctorId);

    /**
     * 根据医生ID和患者姓名模糊查询病历（按记录日期降序）
     *
     * 结合医生身份和患者姓名两个条件进行病历搜索，用于医生端搜索特定患者的病历。
     *
     * 对应的 SQL：SELECT mr.*, d.name, dept.name, p.name, ar.ward_id, w.type, w.location, CASE...END AS ward_status FROM medical_records mr LEFT JOIN ... WHERE mr.doctor_id = #{doctorId} AND p.name LIKE CONCAT('%', #{patientName}, '%') ORDER BY mr.record_date DESC
     *
     * @param doctorId    医生唯一标识ID
     * @param patientName 患者姓名（支持模糊匹配）
     * @return 符合条件的病历列表，按记录日期降序排列
     */
    @Select("SELECT mr.*, d.name AS doctor_name, dept.name AS department_name, " +
            "p.name AS patient_name, ar.ward_id AS ward_id, w.type AS ward_type, " +
            "w.location AS ward_location, " +
            "CASE WHEN ar.admission_id IS NULL THEN '未住院' " +
            "WHEN ar.discharge_date IS NULL THEN '住院中' ELSE '已出院' END AS ward_status " +
            "FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON d.department_id = dept.department_id " +
            "LEFT JOIN patients p ON mr.patient_id = p.patient_id " +
            "LEFT JOIN admission_records ar ON mr.admission_id = ar.admission_id " +
            "LEFT JOIN wards w ON ar.ward_id = w.ward_id " +
            "WHERE mr.doctor_id = #{doctorId} AND p.name LIKE CONCAT('%', #{patientName}, '%') " +
            "ORDER BY mr.record_date DESC")
    List<MedicalRecord> getRecordByDoctorIdAndName(@Param("doctorId") Long doctorId,
                                                     @Param("patientName") String patientName);

    /**
     * 根据病历ID查询病历完整详情
     *
     * 返回最完整的病历信息，包括患者详细信息（年龄、性别、身份证号）、病房费用等。
     * 用于病历详情页面展示。
     *
     * 对应的 SQL：SELECT mr.*, d.name, dept.name, p.name, p.age, p.gender, p.id_card, ar.ward_id, w.type, w.location, w.cost, CASE...END AS ward_status FROM medical_records mr LEFT JOIN ... WHERE mr.record_id = #{recordId}
     *
     * @param recordId 病历记录唯一标识ID
     * @return 病历完整详情实体，如果未找到则返回 null
     */
    @Select("SELECT mr.*, d.name AS doctor_name, dept.name AS department_name, " +
            "p.name AS patient_name, p.age AS patient_age, p.gender AS patient_gender, " +
            "p.id_card AS patient_id_card, ar.ward_id AS ward_id, w.type AS ward_type, " +
            "w.location AS ward_location, w.cost AS ward_cost, " +
            "CASE WHEN ar.admission_id IS NULL THEN '未住院' " +
            "WHEN ar.discharge_date IS NULL THEN '住院中' ELSE '已出院' END AS ward_status " +
            "FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON d.department_id = dept.department_id " +
            "LEFT JOIN patients p ON mr.patient_id = p.patient_id " +
            "LEFT JOIN admission_records ar ON mr.admission_id = ar.admission_id " +
            "LEFT JOIN wards w ON ar.ward_id = w.ward_id " +
            "WHERE mr.record_id = #{recordId}")
    MedicalRecord getMedicalRecordDetailById(@Param("recordId") Long recordId);


    /**
     * 根据预约ID查询对应的最新病历记录（返回一条，按记录日期降序）
     *
     * 用于从预约进入病历查看的场景，获取该预约关联的最新病历。
     *
     * 对应的 SQL：SELECT mr.*, d.name, dept.name, p.name FROM medical_records mr LEFT JOIN doctors d... LEFT JOIN department dept... LEFT JOIN patients p... WHERE mr.appointment_id = #{appointmentId} ORDER BY mr.record_date DESC LIMIT 1
     *
     * @param appointmentId 预约唯一标识ID
     * @return 该预约对应的最新病历记录，如果不存在则返回 null
     */
    @Select("SELECT mr.*, d.name AS doctor_name, dept.name AS department_name, " +
            "p.name AS patient_name FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON d.department_id = dept.department_id " +
            "LEFT JOIN patients p ON mr.patient_id = p.patient_id " +
            "WHERE mr.appointment_id = #{appointmentId} ORDER BY mr.record_date DESC LIMIT 1")
    MedicalRecord getRecordByAppointmentId(@Param("appointmentId") Long appointmentId);

    /**
     * 查询指定患者和医生之间的最新一笔病历记录
     *
     * 用于快速获取医患之间的最后一次诊疗记录。
     *
     * 对应的 SQL：SELECT mr.*, d.name, dept.name, p.name FROM medical_records mr LEFT JOIN doctors d... LEFT JOIN department dept... LEFT JOIN patients p... WHERE mr.patient_id = #{patientId} AND mr.doctor_id = #{doctorId} ORDER BY mr.record_date DESC LIMIT 1
     *
     * @param patientId 患者唯一标识ID
     * @param doctorId  医生唯一标识ID
     * @return 最新一笔病历记录，如果医患之间没有任何记录则返回 null
     */
    @Select("SELECT mr.*, d.name AS doctor_name, dept.name AS department_name, " +
            "p.name AS patient_name FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON d.department_id = dept.department_id " +
            "LEFT JOIN patients p ON mr.patient_id = p.patient_id " +
            "WHERE mr.patient_id = #{patientId} AND mr.doctor_id = #{doctorId} " +
            "ORDER BY mr.record_date DESC LIMIT 1")
    MedicalRecord getLatestRecordByPatientAndDoctor(@Param("patientId") Long patientId,
                                                     @Param("doctorId") Long doctorId);

    /**
     * 根据住院ID更新所有关联病历的状态和结束时间
     *
     * 在患者出院时批量更新与该次住院相关的所有病历状态（如从"住院中"改为"已出院"）。
     * 对应的 SQL：UPDATE medical_records SET status = #{status}, end_at = #{endAt} WHERE admission_id = #{admissionId}
     *
     * @param admissionId 住院记录唯一标识ID
     * @param status      新状态字符串
     * @param endAt       病历结束时间
     * @return 被更新的记录数量
     */
    @Update("UPDATE medical_records SET status = #{status}, end_at = #{endAt} WHERE admission_id = #{admissionId}")
    int updateStatusByAdmissionId(@Param("admissionId") Long admissionId,
                                  @Param("status") String status,
                                  @Param("endAt") java.time.LocalDateTime endAt);

    /**
     * 将指定预约关联的病历的 appointment_id 字段置为 NULL（解除关联）
     *
     * 用于预约取消或数据清理场景，解除病历与预约的关联而非删除病历数据。
     * 对应的 SQL：UPDATE medical_records SET appointment_id = NULL WHERE appointment_id = #{appointmentId}
     *
     * @param appointmentId 预约唯一标识ID
     * @return 被更新的记录数量
     */
    @Update("UPDATE medical_records SET appointment_id = NULL WHERE appointment_id = #{appointmentId}")
    int clearAppointmentId(@Param("appointmentId") Long appointmentId);
}
