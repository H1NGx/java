package com.emr.application.service;

import com.emr.domain.entity.MedicalRecord;
import com.emr.infrastructure.mapper.MedicalRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 医生处方控制类 —— 应用层服务，为医生端提供诊疗记录（处方/病历）的查询功能。
 *
 * 在系统架构中的角色：
 * - 属于 application 层（应用服务层），服务于医生端的处方查询界面
 * - 纯粹的数据查询服务，不涉及写操作和数据修改
 * - 调用 infrastructure 层的 MedicalRecordMapper 完成数据检索
 *
 * 查询能力：
 * - 按医生ID查询其全部诊疗记录列表
 * - 按医生ID + 患者姓名做模糊搜索
 * - 按记录ID查询诊疗记录详情
 *
 * 涉及文档：图21 医生查看处方顺序图
 *
 * 主要方法: getMedicalRecordByDoctorId（按医生查全部记录）、
 *           getMedicalRecordByDoctorIdAndName（按医生+患者姓名组合查询）、
 *           getMedicalRecordDetailById（查询记录详情）
 */
@Service
@RequiredArgsConstructor
public class DoctorPrescriptionController {

    /** 诊疗记录（病历/处方）数据访问 */
    private final MedicalRecordMapper medicalRecordMapper;

    /**
     * 按医生ID查询诊疗记录列表 —— 获取某位医生的全部诊疗记录。
     *
     * 业务场景：医生登录后查看自己开过的所有处方和诊疗记录。
     *
     * 对应文档：图21 - GetMedicalRecordByDoctorId(doctorId)
     *
     * @param doctorId 医生ID
     * @return List<MedicalRecord> 该医生的全部诊疗记录列表（按创建时间降序）
     */
    public List<MedicalRecord> getMedicalRecordByDoctorId(Long doctorId) {
        return medicalRecordMapper.getRecordByDoctorId(doctorId);
    }

    /**
     * 按医生ID和患者姓名查询诊疗记录 —— 支持医生通过患者姓名过滤自己开过的处方。
     *
     * 业务场景：医生在处方列表中搜索某个患者的相关记录，
     *          patientName 支持模糊匹配（LIKE '%name%'）。
     *
     * 对应文档：图21 - GetMedicalRecordByDoctorIdAndName(doctorId, patientName)
     *
     * @param doctorId    医生ID
     * @param patientName 患者姓名（支持模糊匹配）
     * @return List<MedicalRecord> 匹配的诊疗记录列表
     */
    public List<MedicalRecord> getMedicalRecordByDoctorIdAndName(Long doctorId, String patientName) {
        return medicalRecordMapper.getRecordByDoctorIdAndName(doctorId, patientName);
    }

    /**
     * 按记录ID查询诊疗记录详情 —— 获取某条诊疗记录的完整信息。
     *
     * 业务场景：医生点击列表中的某条记录，查看详情（诊断、治疗方案、处方等完整内容）。
     *
     * 对应文档：图21 - GetMedicalRecordDetailById(prescriptionId)
     *
     * @param recordId 诊疗记录ID
     * @return MedicalRecord 诊疗记录详情实体，包含诊断(result)、治疗方案(advice)、处方等完整字段
     */
    public MedicalRecord getMedicalRecordDetailById(Long recordId) {
        return medicalRecordMapper.getMedicalRecordDetailById(recordId);
    }
}
