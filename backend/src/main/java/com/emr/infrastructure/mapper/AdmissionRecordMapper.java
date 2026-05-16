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
