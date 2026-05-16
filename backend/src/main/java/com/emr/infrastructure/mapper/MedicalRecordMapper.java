package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.MedicalRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface MedicalRecordMapper extends BaseMapper<MedicalRecord> {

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

    @Select("SELECT mr.*, d.name AS doctor_name, dept.name AS department_name, " +
            "p.name AS patient_name FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON d.department_id = dept.department_id " +
            "LEFT JOIN patients p ON mr.patient_id = p.patient_id " +
            "WHERE p.name LIKE CONCAT('%', #{patientName}, '%') ORDER BY mr.record_date DESC")
    List<MedicalRecord> getRecordByPatientName(@Param("patientName") String patientName);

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


    @Select("SELECT mr.*, d.name AS doctor_name, dept.name AS department_name, " +
            "p.name AS patient_name FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON d.department_id = dept.department_id " +
            "LEFT JOIN patients p ON mr.patient_id = p.patient_id " +
            "WHERE mr.appointment_id = #{appointmentId} ORDER BY mr.record_date DESC LIMIT 1")
    MedicalRecord getRecordByAppointmentId(@Param("appointmentId") Long appointmentId);

    @Select("SELECT mr.*, d.name AS doctor_name, dept.name AS department_name, " +
            "p.name AS patient_name FROM medical_records mr " +
            "LEFT JOIN doctors d ON mr.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON d.department_id = dept.department_id " +
            "LEFT JOIN patients p ON mr.patient_id = p.patient_id " +
            "WHERE mr.patient_id = #{patientId} AND mr.doctor_id = #{doctorId} " +
            "ORDER BY mr.record_date DESC LIMIT 1")
    MedicalRecord getLatestRecordByPatientAndDoctor(@Param("patientId") Long patientId,
                                                     @Param("doctorId") Long doctorId);

    @Update("UPDATE medical_records SET status = #{status}, end_at = #{endAt} WHERE admission_id = #{admissionId}")
    int updateStatusByAdmissionId(@Param("admissionId") Long admissionId,
                                  @Param("status") String status,
                                  @Param("endAt") java.time.LocalDateTime endAt);

    @Update("UPDATE medical_records SET appointment_id = NULL WHERE appointment_id = #{appointmentId}")
    int clearAppointmentId(@Param("appointmentId") Long appointmentId);
}
