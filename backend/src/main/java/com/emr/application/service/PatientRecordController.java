package com.emr.application.service;

import com.emr.domain.entity.MedicalRecord;
import com.emr.infrastructure.mapper.MedicalRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 患者医疗记录控制类 —— 应用层服务，为患者端提供诊疗记录（病历/处方）的查询功能。
 *
 * 在系统架构中的角色：
 * - 属于 application 层（应用服务层），服务于患者端的"我的病历"界面
 * - 纯粹的数据查询服务，不涉及写操作和数据修改
 * - 调用 infrastructure 层的 MedicalRecordMapper 完成数据检索
 *
 * 查询能力：
 * - 按患者ID查询其全部诊疗记录
 * - 按患者ID + 日期查询（日期过滤）
 * - 按记录ID查询诊疗记录详情
 *
 * 涉及文档：任务书 PatientRecordController
 *
 * 主要方法: getMedicalRecordByPatientId（按患者查全部记录）、
 *           getMedicalRecordByPatientIdAndDate（按患者+日期组合查询）、
 *           getMedicalRecordDetailById（查询记录详情）
 */
@Service
@RequiredArgsConstructor
public class PatientRecordController {

    /** 诊疗记录（病历/处方）数据访问 */
    private final MedicalRecordMapper medicalRecordMapper;

    /**
     * 按患者ID查询诊疗记录列表 —— 获取该患者的全部诊疗记录。
     *
     * 业务场景：患者登录后查看自己的所有就诊记录、处方和诊断结果。
     *
     * @param patientId 患者ID
     * @return List<MedicalRecord> 该患者的全部诊疗记录列表（按创建时间降序）
     */
    public List<MedicalRecord> getMedicalRecordByPatientId(Long patientId) {
        return medicalRecordMapper.getRecordByPatientId(patientId);
    }

    /**
     * 按患者ID和日期查询诊疗记录 —— 支持按日期过滤患者的诊疗记录。
     *
     * 业务场景：患者希望通过日期筛选查找某天的就诊记录。
     *
     * 查询策略：
     * - 如果 date 为 null 或空字符串：降级为查询全部记录（同 getMedicalRecordByPatientId）
     * - 如果 date 非空：只返回该日期的诊疗记录
     *
     * @param patientId 患者ID
     * @param date      日期字符串（格式由 Mapper 层 SQL 解析），可为空
     * @return List<MedicalRecord> 匹配的诊疗记录列表
     */
    public List<MedicalRecord> getMedicalRecordByPatientIdAndDate(Long patientId, String date) {
        // 日期为空时降级为查询全部
        if (date == null || date.trim().isEmpty()) {
            return getMedicalRecordByPatientId(patientId);
        }
        return medicalRecordMapper.getRecordByPatientIdAndDate(patientId, date.trim());
    }

    /**
     * 按记录ID查询诊疗记录详情 —— 获取某条诊疗记录的完整信息。
     *
     * 业务场景：患者点击病历列表中的某条记录，查看完整的诊断、处方、医嘱等内容。
     *
     * @param recordId 诊疗记录ID
     * @return MedicalRecord 诊疗记录详情实体，包含完整的诊断(result)、治疗计划(advice)、处方等字段
     */
    public MedicalRecord getMedicalRecordDetailById(Long recordId) {
        return medicalRecordMapper.getMedicalRecordDetailById(recordId);
    }
}
