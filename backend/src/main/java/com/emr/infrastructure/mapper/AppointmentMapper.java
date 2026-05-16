package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Appointment;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface AppointmentMapper extends BaseMapper<Appointment> {

    @Select("SELECT a.*, d.name AS doctor_name, dept.name AS department_name, " +
            "dept.location AS department_location " +
            "FROM appointments a " +
            "LEFT JOIN doctors d ON a.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON a.department_id = dept.department_id " +
            "WHERE a.patient_id = #{patientId} ORDER BY a.appointment_date DESC")
    List<Appointment> getAppointmentByPatientId(@Param("patientId") Long patientId);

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

    @Select("SELECT COUNT(1) FROM appointments " +
            "WHERE doctor_id = #{doctorId} AND DATE(appointment_date) = #{date} " +
            "AND status <> '已取消'")
    int countDoctorDailyAppointments(@Param("doctorId") Long doctorId,
                                     @Param("date") String date);

    @Select("SELECT COUNT(1) FROM appointments " +
            "WHERE doctor_id = #{doctorId} AND patient_id = #{patientId} " +
            "AND DATE(appointment_date) = #{date} AND status <> '已取消'")
    int countPatientDoctorSameDay(@Param("doctorId") Long doctorId,
                                  @Param("patientId") Long patientId,
                                  @Param("date") String date);

    @Select("SELECT COUNT(1) FROM appointments " +
            "WHERE doctor_id = #{doctorId} AND status = '\u5c31\u8bca\u4e2d' " +
            "AND DATE(appointment_date) = (SELECT DATE(a.appointment_date) FROM appointments a WHERE a.appointment_id = #{appointmentId}) " +
            "AND appointment_id <> #{appointmentId}")
    int countOtherInConsultation(@Param("doctorId") Long doctorId,
                                 @Param("appointmentId") Long appointmentId);

    @Update("UPDATE appointments SET status = #{status} WHERE appointment_id = #{appointmentId}")
    void updateStatus(@Param("appointmentId") Long appointmentId, @Param("status") String status);

    @Delete("DELETE FROM appointments_cancelled WHERE patient_id = #{patientId}")
    int deleteCancelledByPatientId(@Param("patientId") Long patientId);

    @Delete("DELETE FROM appointments_cancelled WHERE doctor_id = #{doctorId}")
    int deleteCancelledByDoctorId(@Param("doctorId") Long doctorId);
}
