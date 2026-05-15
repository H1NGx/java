package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Appointment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface AppointmentMapper extends BaseMapper<Appointment> {

    @Select("SELECT a.*, d.name AS doctor_name, dept.name AS department_name FROM appointments a " +
            "LEFT JOIN doctors d ON a.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON a.department_id = dept.department_id " +
            "WHERE a.patient_id = #{patientId} ORDER BY a.appointment_date DESC")
    List<Appointment> getAppointmentByPatientId(@Param("patientId") Long patientId);

    @Select("SELECT a.*, d.name AS doctor_name FROM appointments a " +
            "LEFT JOIN doctors d ON a.doctor_id = d.doctor_id " +
            "WHERE a.doctor_id = #{doctorId} AND DATE(a.appointment_date) = #{date} " +
            "ORDER BY a.appointment_date")
    List<Appointment> getAppointmentByDoctorIdAndDate(@Param("doctorId") Long doctorId,
                                                        @Param("date") String date);

    @Update("UPDATE appointments SET status = #{status} WHERE appointment_id = #{appointmentId}")
    void updateStatus(@Param("appointmentId") Long appointmentId, @Param("status") String status);
}
