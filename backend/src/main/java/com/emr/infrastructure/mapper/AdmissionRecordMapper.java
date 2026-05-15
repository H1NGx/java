package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.AdmissionRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface AdmissionRecordMapper extends BaseMapper<AdmissionRecord> {

    @Select("SELECT ar.*, w.type AS ward_type, w.location AS ward_location " +
            "FROM admission_records ar " +
            "LEFT JOIN wards w ON ar.ward_id = w.ward_id " +
            "WHERE ar.patient_id = #{patientId} ORDER BY ar.admission_date DESC")
    List<AdmissionRecord> getAdmissionByPatientId(@Param("patientId") Long patientId);

    @Update("UPDATE admission_records SET discharge_date = #{dischargeDate}, status = '已出院' " +
            "WHERE admission_id = #{admissionId}")
    void completeDischarge(@Param("admissionId") Long admissionId,
                           @Param("dischargeDate") java.time.LocalDateTime dischargeDate);
}
