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

@Mapper
public interface CheckInRecordMapper extends BaseMapper<CheckInRecord> {

    @Select("SELECT * FROM check_in_records WHERE appointment_id = #{appointmentId} LIMIT 1")
    CheckInRecord getByAppointmentId(@Param("appointmentId") Long appointmentId);

    @Select("SELECT COALESCE(MAX(sequence_no), 0) FROM check_in_records " +
            "WHERE doctor_id = #{doctorId} AND check_in_date = #{date}")
    int getMaxSequenceNo(@Param("doctorId") Long doctorId, @Param("date") LocalDate date);

    @Select("SELECT COALESCE(MAX(sequence_no), 0) FROM check_in_records " +
            "WHERE nurse_id = #{nurseId} AND check_in_date = #{date}")
    int getMaxSequenceNoByNurseId(@Param("nurseId") Long nurseId, @Param("date") LocalDate date);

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
            "WHERE DATE(a.appointment_date) = #{date} AND a.status <> '已取消' " +
            "ORDER BY CASE a.status " +
            "WHEN '已签到' THEN 1 " +
            "WHEN '就诊中' THEN 2 " +
            "WHEN '住院中' THEN 3 " +
            "WHEN '已完成' THEN 4 " +
            "WHEN '已出院' THEN 4 " +
            "WHEN '待就诊' THEN 5 " +
            "ELSE 6 END, " +
            "CASE WHEN c.check_in_time IS NULL THEN 1 ELSE 0 END, c.check_in_time, c.sequence_no, a.appointment_date")
    List<Appointment> getTodayQueueByNurseId(@Param("nurseId") Long nurseId, @Param("date") LocalDate date);

    @Update("UPDATE check_in_records SET status = #{status} WHERE appointment_id = #{appointmentId}")
    int updateStatusByAppointmentId(@Param("appointmentId") Long appointmentId, @Param("status") String status);

    @Update("UPDATE check_in_records SET status = #{status}, check_in_time = #{checkInTime} WHERE appointment_id = #{appointmentId}")
    int updateStatusAndTimeByAppointmentId(@Param("appointmentId") Long appointmentId,
                                           @Param("status") String status,
                                           @Param("checkInTime") LocalDateTime checkInTime);

    @Delete("DELETE FROM check_in_records WHERE patient_id = #{patientId}")
    int deleteByPatientId(@Param("patientId") Long patientId);

    @Delete("DELETE FROM check_in_records WHERE doctor_id = #{doctorId}")
    int deleteByDoctorId(@Param("doctorId") Long doctorId);

    @Delete("DELETE FROM check_in_records WHERE nurse_id = #{nurseId}")
    int deleteByNurseId(@Param("nurseId") Long nurseId);
}
