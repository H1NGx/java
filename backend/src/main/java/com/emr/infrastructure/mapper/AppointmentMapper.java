package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Appointment;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 预约挂号 Mapper 接口
 *
 * 负责预约挂号（appointments）表的数据访问操作，是系统的核心业务 Mapper 之一。
 * 涵盖患者端查看预约、医生端查看预约队列、预约状态更新、取消预约删除等功能。
 * 每个方法都涉及多表关联查询，以获取完整的业务信息（医生名称、科室信息、患者信息、住院状态等）。
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：Appointment
 * 主要关联表：doctors（医生）、department（科室）、patients（患者）、
 *            medical_records（病历）、admission_records（住院记录）、appointments_cancelled（已取消预约）
 */
@Mapper
public interface AppointmentMapper extends BaseMapper<Appointment> {

    /**
     * 根据患者ID查询该患者的所有预约记录（按预约日期降序）
     *
     * 关联查询医生姓名、科室名称、科室位置，用于患者端"我的预约"列表展示。
     *
     * 对应的 SQL：SELECT a.*, d.name AS doctor_name, dept.name AS department_name, dept.location AS department_location FROM appointments a LEFT JOIN doctors d ... LEFT JOIN department dept ... WHERE a.patient_id = #{patientId} ORDER BY a.appointment_date DESC
     *
     * @param patientId 患者唯一标识ID
     * @return 该患者的所有预约记录列表（含医生和科室关联信息），按预约日期降序排列
     */
    @Select("SELECT a.*, d.name AS doctor_name, dept.name AS department_name, " +
            "dept.location AS department_location " +
            "FROM appointments a " +
            "LEFT JOIN doctors d ON a.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON a.department_id = dept.department_id " +
            "WHERE a.patient_id = #{patientId} ORDER BY a.appointment_date DESC")
    List<Appointment> getAppointmentByPatientId(@Param("patientId") Long patientId);

    /**
     * 根据医生ID和预约日期查询预约列表（医生端工作日历视图）
     *
     * 排除"已取消"、"已完成"、"已出院"状态的预约，仅显示有效预约。
     * 同时查询是否已有病历记录（has_medical_record）和当前住院病房ID（ward_id）。
     * 按就诊状态排序：就诊中 > 已签到 > 住院中 > 待就诊 > 其他。
     * 当 date 参数为 NULL 时，DATE(a.appointment_date) = NULL 恒为 FALSE，
     * 这会排除所有记录，因此调用方应传入真实日期或使用无日期的重载方法。
     *
     * 对应的 SQL：SELECT a.*, p.name ..., ar.ward_id ..., EXISTS(...) AS has_medical_record FROM appointments a LEFT JOIN patients p ... LEFT JOIN department dept ... LEFT JOIN admission_records ar ... WHERE a.doctor_id = #{doctorId} AND (...) AND a.status NOT IN ('已取消', '已完成', '已出院') ORDER BY CASE a.status ...
     *
     * @param doctorId 医生唯一标识ID
     * @param date     预约日期（格式如 "2025-01-01"），可为 null（此时不限定日期）
     * @return 符合条件的预约列表，包含患者信息、科室信息、住院状态、病历状态
     */
    @Select("SELECT a.*, p.name AS patient_name, p.gender AS patient_gender, " +
            "p.age AS patient_age, p.contact AS patient_contact, dept.name AS department_name, " +
            "dept.location AS department_location, ar.ward_id AS ward_id, " +
            "EXISTS(SELECT 1 FROM medical_records mr WHERE mr.appointment_id = a.appointment_id) AS has_medical_record " +
            "FROM appointments a " +
            "LEFT JOIN patients p ON a.patient_id = p.patient_id " +
            "LEFT JOIN department dept ON a.department_id = dept.department_id " +
            "LEFT JOIN admission_records ar ON ar.appointment_id = a.appointment_id AND ar.discharge_date IS NULL " +
            "WHERE a.doctor_id = #{doctorId} " +
            "AND (#{date} IS NULL OR DATE(a.appointment_date) = #{date}) " +
            "AND a.status NOT IN ('已取消', '已完成', '已出院') " +
            "ORDER BY CASE a.status " +
            "WHEN '就诊中' THEN 1 " +
            "WHEN '已签到' THEN 2 " +
            "WHEN '住院中' THEN 3 " +
            "WHEN '待就诊' THEN 4 " +
            "ELSE 5 END, a.appointment_date")
    List<Appointment> getAppointmentByDoctorIdAndDate(@Param("doctorId") Long doctorId,
                                                        @Param("date") String date);

    /**
     * 根据医生ID查询该医生的所有有效预约列表（不限日期，用于医生端"我的患者"总览）
     *
     * 与 getAppointmentByDoctorIdAndDate 类似，但不过滤日期，返回该医生的全部有效预约。
     * 排除"已取消"、"已完成"、"已出院"状态的预约。
     * 按就诊状态排序：就诊中 > 已签到 > 住院中 > 待就诊 > 其他。
     *
     * 对应的 SQL：SELECT a.*, p.name ... FROM appointments a LEFT JOIN patients p ... WHERE a.doctor_id = #{doctorId} AND a.status NOT IN ('已取消', '已完成', '已出院') ORDER BY CASE a.status ...
     *
     * @param doctorId 医生唯一标识ID
     * @return 该医生的所有有效预约列表，包含患者信息、科室信息、住院状态、病历状态
     */
    @Select("SELECT a.*, p.name AS patient_name, p.gender AS patient_gender, " +
            "p.age AS patient_age, p.contact AS patient_contact, dept.name AS department_name, " +
            "dept.location AS department_location, ar.ward_id AS ward_id, " +
            "EXISTS(SELECT 1 FROM medical_records mr WHERE mr.appointment_id = a.appointment_id) AS has_medical_record " +
            "FROM appointments a " +
            "LEFT JOIN patients p ON a.patient_id = p.patient_id " +
            "LEFT JOIN department dept ON a.department_id = dept.department_id " +
            "LEFT JOIN admission_records ar ON ar.appointment_id = a.appointment_id AND ar.discharge_date IS NULL " +
            "WHERE a.doctor_id = #{doctorId} AND a.status NOT IN ('已取消', '已完成', '已出院') " +
            "ORDER BY CASE a.status " +
            "WHEN '就诊中' THEN 1 " +
            "WHEN '已签到' THEN 2 " +
            "WHEN '住院中' THEN 3 " +
            "WHEN '待就诊' THEN 4 " +
            "ELSE 5 END, a.appointment_date")
    List<Appointment> getAppointmentByDoctorId(@Param("doctorId") Long doctorId);

    /**
     * 统计某位医生在某天的有效预约数量（用于每日预约限额校验）
     *
     * 排除"已取消"状态的预约，仅统计有效预约。
     *
     * 对应的 SQL：SELECT COUNT(1) FROM appointments WHERE doctor_id = #{doctorId} AND DATE(appointment_date) = #{date} AND status <> '已取消'
     *
     * @param doctorId 医生唯一标识ID
     * @param date     统计日期（格式如 "2025-01-01"）
     * @return 当天有效预约数量
     */
    @Select("SELECT COUNT(1) FROM appointments " +
            "WHERE doctor_id = #{doctorId} AND DATE(appointment_date) = #{date} " +
            "AND status <> '已取消'")
    int countDoctorDailyAppointments(@Param("doctorId") Long doctorId,
                                     @Param("date") String date);

    /**
     * 统计某位患者在同一天向同一位医生的预约数量（防止同一患者同一天重复预约同一医生）
     *
     * 排除"已取消"状态的预约。
     *
     * 对应的 SQL：SELECT COUNT(1) FROM appointments WHERE doctor_id = #{doctorId} AND patient_id = #{patientId} AND DATE(appointment_date) = #{date} AND status <> '已取消'
     *
     * @param doctorId  医生唯一标识ID
     * @param patientId 患者唯一标识ID
     * @param date      预约日期（格式如 "2025-01-01"）
     * @return 当天该患者对该医生的预约数量
     */
    @Select("SELECT COUNT(1) FROM appointments " +
            "WHERE doctor_id = #{doctorId} AND patient_id = #{patientId} " +
            "AND DATE(appointment_date) = #{date} AND status <> '已取消'")
    int countPatientDoctorSameDay(@Param("doctorId") Long doctorId,
                                  @Param("patientId") Long patientId,
                                  @Param("date") String date);

    /**
     * 统计同一天同一位医生除当前预约外还有多少"就诊中"的预约
     *
     * 用于防止同一医生同时有多个"就诊中"的患者，确保就诊流程的唯一性。
     * 通过子查询获取当前预约的日期，再统计同天的就诊中预约（排除当前预约自身）。
     *
     * 对应的 SQL：SELECT COUNT(1) FROM appointments WHERE doctor_id = #{doctorId} AND status = '就诊中' AND DATE(appointment_date) = (SELECT DATE(a.appointment_date) FROM appointments a WHERE a.appointment_id = #{appointmentId}) AND appointment_id <> #{appointmentId}
     *
     * @param doctorId      医生唯一标识ID
     * @param appointmentId 当前预约ID（排除统计自身）
     * @return 同一天其他"就诊中"预约的数量
     */
    @Select("SELECT COUNT(1) FROM appointments " +
            "WHERE doctor_id = #{doctorId} AND status = '就诊中' " +
            "AND DATE(appointment_date) = (SELECT DATE(a.appointment_date) FROM appointments a WHERE a.appointment_id = #{appointmentId}) " +
            "AND appointment_id <> #{appointmentId}")
    int countOtherInConsultation(@Param("doctorId") Long doctorId,
                                 @Param("appointmentId") Long appointmentId);

    /**
     * 更新指定预约的状态
     *
     * 用于预约生命周期管理：待就诊 -> 已签到 -> 就诊中 -> 已完成/已取消/住院中 -> 已出院
     *
     * 对应的 SQL：UPDATE appointments SET status = #{status} WHERE appointment_id = #{appointmentId}
     *
     * @param appointmentId 预约唯一标识ID
     * @param status        新状态字符串（如："待就诊"、"已签到"、"就诊中"、"已完成"、"已取消"、"住院中"、"已出院"）
     */
    @Update("UPDATE appointments SET status = #{status} WHERE appointment_id = #{appointmentId}")
    void updateStatus(@Param("appointmentId") Long appointmentId, @Param("status") String status);

    /**
     * 删除指定患者的取消预约记录（从 appointments_cancelled 表）
     *
     * 用于数据清理，在患者注销账户时清除其取消预约的历史记录。
     * 对应的 SQL：DELETE FROM appointments_cancelled WHERE patient_id = #{patientId}
     *
     * @param patientId 患者唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE FROM appointments_cancelled WHERE patient_id = #{patientId}")
    int deleteCancelledByPatientId(@Param("patientId") Long patientId);

    /**
     * 删除指定医生的取消预约记录（从 appointments_cancelled 表）
     *
     * 用于数据清理，在医生注销账户时清除相关取消预约的历史记录。
     * 对应的 SQL：DELETE FROM appointments_cancelled WHERE doctor_id = #{doctorId}
     *
     * @param doctorId 医生唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE FROM appointments_cancelled WHERE doctor_id = #{doctorId}")
    int deleteCancelledByDoctorId(@Param("doctorId") Long doctorId);
}
