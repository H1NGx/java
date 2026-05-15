package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.AdmissionRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AdmissionRecordMapper extends BaseMapper<AdmissionRecord> {

    @Select("SELECT ar.*, w.type AS ward_type, w.location AS ward_location " +
            "FROM admission_records ar " +
            "LEFT JOIN wards w ON ar.ward_id = w.ward_id " +
            "WHERE ar.patient_id = #{patientId} ORDER BY ar.admission_date DESC")
    List<AdmissionRecord> getAdmissionByPatientId(@Param("patientId") Long patientId);

    @Select("SELECT DISTINCT ar.*, p.name AS patient_name, w.type AS ward_type, " +
            "w.location AS ward_location, d.name AS doctor_name " +
            "FROM admission_records ar " +
            "LEFT JOIN patients p ON ar.patient_id = p.patient_id " +
            "LEFT JOIN wards w ON ar.ward_id = w.ward_id " +
            "LEFT JOIN medical_records mr ON mr.admission_id = ar.admission_id " +
            "LEFT JOIN appointments a ON ar.appointment_id = a.appointment_id " +
            "LEFT JOIN doctors d ON COALESCE(mr.doctor_id, a.doctor_id) = d.doctor_id " +
            "WHERE (mr.doctor_id = #{doctorId} OR a.doctor_id = #{doctorId}) " +
            "AND ar.discharge_date IS NULL " +
            "AND ar.status IN ('住院中', 'ADMITTED') " +
            "ORDER BY ar.admission_date DESC")
    List<AdmissionRecord> getActiveAdmissionsByDoctorId(@Param("doctorId") Long doctorId);

    @Select("SELECT DISTINCT ar.*, p.name AS patient_name, w.type AS ward_type, " +
            "w.location AS ward_location, d.name AS doctor_name, " +
            "GROUP_CONCAT(DISTINCT n.name ORDER BY n.nurse_id SEPARATOR '、') AS nurse_names " +
            "FROM admission_records ar " +
            "LEFT JOIN patients p ON ar.patient_id = p.patient_id " +
            "LEFT JOIN wards w ON ar.ward_id = w.ward_id " +
            "LEFT JOIN medical_records mr ON mr.admission_id = ar.admission_id " +
            "LEFT JOIN appointments a ON ar.appointment_id = a.appointment_id " +
            "LEFT JOIN doctors d ON COALESCE(mr.doctor_id, a.doctor_id) = d.doctor_id " +
            "LEFT JOIN admission_nurse_relations anr ON anr.admission_id = ar.admission_id AND anr.status = '在护' " +
            "LEFT JOIN nurses n ON n.nurse_id = anr.nurse_id " +
            "LEFT JOIN doctor_nurse_relations dnr ON dnr.doctor_id = COALESCE(mr.doctor_id, a.doctor_id) " +
            "WHERE (anr.nurse_id = #{nurseId} OR dnr.nurse_id = #{nurseId}) " +
            "AND ar.discharge_date IS NULL " +
            "AND ar.status IN ('住院中', 'ADMITTED') " +
            "GROUP BY ar.admission_id " +
            "ORDER BY ar.admission_date DESC")
    List<AdmissionRecord> getActiveAdmissionsByNurseId(@Param("nurseId") Long nurseId);

    @Select("SELECT ar.*, p.name AS patient_name, w.type AS ward_type, " +
            "w.location AS ward_location " +
            "FROM admission_records ar " +
            "LEFT JOIN patients p ON ar.patient_id = p.patient_id " +
            "LEFT JOIN wards w ON ar.ward_id = w.ward_id " +
            "WHERE ar.admission_id = #{admissionId}")
    AdmissionRecord getAdmissionDetailById(@Param("admissionId") Long admissionId);

    @Update("UPDATE admission_records SET discharge_date = #{dischargeDate}, status = #{status} " +
            "WHERE admission_id = #{admissionId}")
    int updateDischarge(@Param("admissionId") Long admissionId,
                        @Param("dischargeDate") LocalDateTime dischargeDate,
                        @Param("status") String status);

    @Update("UPDATE admission_records SET discharge_date = #{dischargeDate}, status = '已出院' " +
            "WHERE admission_id = #{admissionId}")
    void completeDischarge(@Param("admissionId") Long admissionId,
                           @Param("dischargeDate") LocalDateTime dischargeDate);

    @Update("UPDATE admission_records SET appointment_id = NULL WHERE appointment_id = #{appointmentId}")
    int clearAppointmentId(@Param("appointmentId") Long appointmentId);
}
