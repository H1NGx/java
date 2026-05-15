package com.emr.application.service;

import com.emr.domain.entity.MedicalRecord;
import com.emr.infrastructure.mapper.MedicalRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 医生处方控制类 (文档 图21 医生查看处方顺序图)
 * 方法: GetMedicalRecordByDoctorId, GetMedicalRecordByDoctorIdAndName,
 *       GetMedicalRecordDetailById
 */
@Service
@RequiredArgsConstructor
public class DoctorPrescriptionController {

    private final MedicalRecordMapper medicalRecordMapper;

    /**
     * 图21: GetMedicalRecordByDoctorId(doctorId)
     */
    public List<MedicalRecord> getMedicalRecordByDoctorId(Long doctorId) {
        return medicalRecordMapper.getRecordByDoctorId(doctorId);
    }

    /**
     * 图21: GetMedicalRecordByDoctorIdAndName(doctorId, patientName, pageNo)
     */
    public List<MedicalRecord> getMedicalRecordByDoctorIdAndName(Long doctorId, String patientName) {
        return medicalRecordMapper.getRecordByDoctorIdAndName(doctorId, patientName);
    }

    /**
     * 图21: GetMedicalRecordDetailById(prescriptionId)
     */
    public MedicalRecord getMedicalRecordDetailById(Long recordId) {
        return medicalRecordMapper.getMedicalRecordDetailById(recordId);
    }
}
