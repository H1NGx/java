package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.MedicalRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface MedicalRecordMapper extends BaseMapper<MedicalRecord> {

    @Select("SELECT mr.*, d.name AS doctor_name FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "WHERE mr.patient_id = #{patientId} ORDER BY mr.record_date DESC")
    List<MedicalRecord> getRecordByPatientId(@Param("patientId") Long patientId);

    @Select("SELECT mr.*, d.name AS doctor_name FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "LEFT JOIN patients p ON mr.patient_id = p.patient_id " +
            "WHERE p.name LIKE CONCAT('%', #{patientName}, '%') ORDER BY mr.record_date DESC")
    List<MedicalRecord> getRecordByPatientName(@Param("patientName") String patientName);

    @Select("SELECT mr.*, d.name AS doctor_name FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "WHERE mr.doctor_id = #{doctorId} ORDER BY mr.record_date DESC")
    List<MedicalRecord> getRecordByDoctorId(@Param("doctorId") Long doctorId);

    @Select("SELECT mr.*, d.name AS doctor_name FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "LEFT JOIN patients p ON mr.patient_id = p.patient_id " +
            "WHERE mr.doctor_id = #{doctorId} AND p.name LIKE CONCAT('%', #{patientName}, '%') " +
            "ORDER BY mr.record_date DESC")
    List<MedicalRecord> getRecordByDoctorIdAndName(@Param("doctorId") Long doctorId,
                                                     @Param("patientName") String patientName);

    @Select("SELECT mr.*, d.name AS doctor_name, dept.name AS department_name, " +
            "p.name AS patient_name, p.age AS patient_age, p.gender AS patient_gender, " +
            "p.id_card AS patient_id_card " +
            "FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON d.department_id = dept.department_id " +
            "LEFT JOIN patients p ON mr.patient_id = p.patient_id " +
            "WHERE mr.record_id = #{recordId}")
    MedicalRecord getMedicalRecordDetailById(@Param("recordId") Long recordId);
}
