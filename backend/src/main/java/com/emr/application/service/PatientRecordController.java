package com.emr.application.service;

import com.emr.domain.entity.MedicalRecord;
import com.emr.infrastructure.mapper.MedicalRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 病人医疗记录控制类 (任务书 PatientRecordController)
 * 方法: queryMyMedicalRecords, getMedicalRecordByPatientId,
 *       getMedicalRecordByPatientIdAndDate, getMedicalRecordDetailById
 */
@Service
@RequiredArgsConstructor
public class PatientRecordController {

    private final MedicalRecordMapper medicalRecordMapper;

    public List<MedicalRecord> getMedicalRecordByPatientId(Long patientId) {
        return medicalRecordMapper.getRecordByPatientId(patientId);
    }

    public List<MedicalRecord> getMedicalRecordByPatientIdAndDate(Long patientId, String date) {
        if (date == null || date.trim().isEmpty()) {
            return getMedicalRecordByPatientId(patientId);
        }
        return medicalRecordMapper.getRecordByPatientIdAndDate(patientId, date.trim());
    }

    public MedicalRecord getMedicalRecordDetailById(Long recordId) {
        return medicalRecordMapper.getMedicalRecordDetailById(recordId);
    }
}
