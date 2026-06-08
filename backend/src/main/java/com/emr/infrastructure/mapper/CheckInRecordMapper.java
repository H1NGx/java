package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.CheckInRecord;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 签到记录 Mapper 接口
 *
 * 负责签到记录（check_in_records）表的数据访问操作，管理患者就诊时的签到流程。
 * 包括签到记录的创建、序列号生成、排队队列查询、签到状态更新等核心功能。
 * 也提供按各个角色维度查询今日排队队列的能力。
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：CheckInRecord
 * 主要关联表：appointments（预约）、doctors（医生）、patients（患者）、
 *            department（科室）、nurses（护士）、doctor_nurse_relations（医护关系）
 */
@Mapper
public interface CheckInRecordMapper extends BaseMapper<CheckInRecord> {

    /**
     * 根据预约ID查询对应的签到记录
     *
     * 每个预约最多有一条签到记录，使用 LIMIT 1 确保只返回一条。
     *
     * 对应的 SQL：SELECT * FROM check_in_records WHERE appointment_id = #{appointmentId} LIMIT 1
     *
     * @param appointmentId 预约唯一标识ID
     * @return 签到记录实体，如果未签到则返回 null
     */
    @Select("SELECT * FROM check_in_records WHERE appointment_id = #{appointmentId} LIMIT 1")
    CheckInRecord getByAppointmentId(@Param("appointmentId") Long appointmentId);

    /**
     * 获取某医生在某天的最大候诊序号（用于生成新签到患者的排队号）
     *
     * 使用 COALESCE 确保当天没有签到记录时返回 0。
     * 新的签到患者排在已有队列的末尾（sequence_no + 1）。
     *
     * 对应的 SQL：SELECT COALESCE(MAX(sequence_no), 0) FROM check_in_records WHERE doctor_id = #{doctorId} AND check_in_date = #{date}
     *
     * @param doctorId 医生唯一标识ID
     * @param date     签到日期
     * @return 当天该医生的最大排队序号，0表示还没有患者签到
     */
    @Select("SELECT COALESCE(MAX(sequence_no), 0) FROM check_in_records " +
            "WHERE doctor_id = #{doctorId} AND check_in_date = #{date}")
    int getMaxSequenceNo(@Param("doctorId") Long doctorId, @Param("date") LocalDate date);

    /**
     * 获取某护士在某天处理的最大签到序号
     *
     * 用于护士端签到管理，生成护士维度的排队号。
     *
     * 对应的 SQL：SELECT COALESCE(MAX(sequence_no), 0) FROM check_in_records WHERE nurse_id = #{nurseId} AND check_in_date = #{date}
     *
     * @param nurseId 护士唯一标识ID
     * @param date    签到日期
     * @return 当天该护士处理的最大排队序号
     */
    @Select("SELECT COALESCE(MAX(sequence_no), 0) FROM check_in_records " +
            "WHERE nurse_id = #{nurseId} AND check_in_date = #{date}")
    int getMaxSequenceNoByNurseId(@Param("nurseId") Long nurseId, @Param("date") LocalDate date);

    /**
     * 根据护士ID和日期查询当天候诊队列
     *
     * 通过 doctor_nurse_relations 关系表过滤该护士关联医生的所有预约，
     * 仅返回当天状态为"就诊中"、"已签到"、"待就诊"的有效预约。
     * 排序规则：
     * 1. 按预约状态：就诊中 > 已签到 > 待就诊 > 其他
     * 2. 未签到的排在已签到的后面
     * 3. 已签到的按签到时间升序
     * 4. 同签到时间的按序号升序
     * 5. 最后按预约日期升序
     * 返回的是 Appointment 实体，但包含了 check_in_records 和 nurses 表的关联字段。
     *
     * 对应的 SQL：SELECT a.*, p.name, p.gender, p.age, p.contact, d.name, dept.name, dept.location, c.check_in_id, c.sequence_no, c.check_in_time, c.status, n.name FROM appointments a JOIN doctor_nurse_relations r... LEFT JOIN ... WHERE DATE(a.appointment_date) = #{date} AND a.status IN ('就诊中', '已签到', '待就诊') ORDER BY CASE a.status...
     *
     * @param nurseId 护士唯一标识ID
     * @param date    查询日期
     * @return 当天候诊队列列表（Appointment 实体附带签到信息）
     */
    @Select("SELECT a.*, p.name AS patient_name, p.gender AS patient_gender, " +
            "p.age AS patient_age, p.contact AS patient_contact, d.name AS doctor_name, " +
            "dept.name AS department_name, dept.location AS department_location, " +
            "c.check_in_id AS check_in_id, c.sequence_no AS sequence_no, " +
            "c.check_in_time AS check_in_time, c.status AS check_in_status, n.name AS nurse_name " +
            "FROM appointments a " +
            "JOIN doctor_nurse_relations r ON r.doctor_id = a.doctor_id AND r.nurse_id = #{nurseId} " +
            "LEFT JOIN patients p ON a.patient_id = p.patient_id " +
            "LEFT JOIN doctors d ON a.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON a.department_id = dept.department_id " +
            "LEFT JOIN check_in_records c ON c.appointment_id = a.appointment_id " +
            "LEFT JOIN nurses n ON c.nurse_id = n.nurse_id " +
            "WHERE DATE(a.appointment_date) = #{date} " +
            "AND a.status IN ('就诊中', '已签到', '待就诊') " +
            "ORDER BY CASE a.status " +
            "WHEN '就诊中' THEN 1 " +
            "WHEN '已签到' THEN 2 " +
            "WHEN '待就诊' THEN 3 " +
            "ELSE 4 END, " +
            "CASE WHEN c.check_in_time IS NULL THEN 1 ELSE 0 END, c.check_in_time, c.sequence_no, a.appointment_date")
    List<Appointment> getTodayQueueByNurseId(@Param("nurseId") Long nurseId, @Param("date") LocalDate date);

    /**
     * 根据预约ID更新签到状态
     *
     * 用于管理签到记录的生命周期（如：已签到 -> 已就诊）。
     * 对应的 SQL：UPDATE check_in_records SET status = #{status} WHERE appointment_id = #{appointmentId}
     *
     * @param appointmentId 预约唯一标识ID
     * @param status        新状态字符串
     * @return 被更新的记录数量
     */
    @Update("UPDATE check_in_records SET status = #{status} WHERE appointment_id = #{appointmentId}")
    int updateStatusByAppointmentId(@Param("appointmentId") Long appointmentId, @Param("status") String status);

    /**
     * 根据预约ID同时更新签到状态和签到时间
     *
     * 通常在患者实际就诊时调用，记录就诊时间和状态变更。
     * 对应的 SQL：UPDATE check_in_records SET status = #{status}, check_in_time = #{checkInTime} WHERE appointment_id = #{appointmentId}
     *
     * @param appointmentId 预约唯一标识ID
     * @param status        新状态字符串
     * @param checkInTime   签到/就诊时间
     * @return 被更新的记录数量
     */
    @Update("UPDATE check_in_records SET status = #{status}, check_in_time = #{checkInTime} WHERE appointment_id = #{appointmentId}")
    int updateStatusAndTimeByAppointmentId(@Param("appointmentId") Long appointmentId,
                                           @Param("status") String status,
                                           @Param("checkInTime") LocalDateTime checkInTime);

    /**
     * 删除指定患者的所有签到记录（用于患者账户注销时的数据清理）
     *
     * 对应的 SQL：DELETE FROM check_in_records WHERE patient_id = #{patientId}
     *
     * @param patientId 患者唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE FROM check_in_records WHERE patient_id = #{patientId}")
    int deleteByPatientId(@Param("patientId") Long patientId);

    /**
     * 删除指定医生的所有签到记录（用于医生账户注销时的数据清理）
     *
     * 对应的 SQL：DELETE FROM check_in_records WHERE doctor_id = #{doctorId}
     *
     * @param doctorId 医生唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE FROM check_in_records WHERE doctor_id = #{doctorId}")
    int deleteByDoctorId(@Param("doctorId") Long doctorId);

    /**
     * 删除指定护士的所有签到记录（用于护士账户注销时的数据清理）
     *
     * 对应的 SQL：DELETE FROM check_in_records WHERE nurse_id = #{nurseId}
     *
     * @param nurseId 护士唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE FROM check_in_records WHERE nurse_id = #{nurseId}")
    int deleteByNurseId(@Param("nurseId") Long nurseId);
}
