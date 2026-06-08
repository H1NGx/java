package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;

/**
 * 医疗记录（病历）实体类
 * <p>
 * 对应数据库表 medical_records，记录医生的诊断结果和处方等信息。
 * 每次就诊产生一条医疗记录，是电子病历系统的核心数据。
 * 包含诊断、治疗方案、处方内容，可关联入院记录。
 * (任务书类图 MedicalRecord)
 * <p>
 * 核心属性: recordId（主键）, patientId, doctorId, appointmentId, recordDate,
 *           diagnosis（诊断结果）, treatmentPlan（治疗方案）,
 *           prescriptionContent（处方内容）, admissionId, status, endAt
 * <p>
 * 业务方法: getRecordByPatientId（按患者查询病历）,
 *           getRecordByPatientName（按患者姓名查询病历）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("medical_records")
public class MedicalRecord {

    /**
     * 病历主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long recordId;

    /**
     * 患者ID，关联 patients 表
     */
    @TableField("patient_id")
    private Long patientId;

    /**
     * 医生ID，关联 doctors 表
     */
    @TableField("doctor_id")
    private Long doctorId;

    /**
     * 预约ID，关联 appointments 表，记录本次就诊对应的预约
     */
    @TableField("appointment_id")
    private Long appointmentId;

    /**
     * 就诊/记录日期时间
     */
    @TableField("record_date")
    private LocalDateTime recordDate;

    /**
     * 诊断结果，医生对患者病情的判断描述
     */
    private String diagnosis;

    /**
     * 治疗方案，医生制定的治疗计划和措施
     */
    @TableField("treatment_plan")
    private String treatmentPlan;

    /**
     * 处方内容，医生开具的药物处方详情
     */
    @TableField("prescription_content")
    private String prescriptionContent;

    /**
     * 入院记录ID，关联 admission_records 表（如果患者住院则关联）
     */
    @TableField("admission_id")
    private Long admissionId;

    /**
     * 病历状态（如：就诊中、已完成、已入院）
     */
    private String status;

    /**
     * 诊疗结束时间
     */
    @TableField("end_at")
    private LocalDateTime endAt;

    // ===== 以下字段为数据库表中不存在的临时展示字段 =====

    /**
     * 患者姓名（非数据库字段，用于列表展示）
     */
    @TableField(exist = false)
    private String patientName;

    /**
     * 患者年龄（非数据库字段，用于展示）
     */
    @TableField(exist = false)
    private Integer patientAge;

    /**
     * 患者性别（非数据库字段，用于展示）
     */
    @TableField(exist = false)
    private String patientGender;

    /**
     * 患者身份证号（非数据库字段，用于展示）
     */
    @TableField(exist = false)
    private String patientIdCard;

    /**
     * 医生姓名（非数据库字段，用于展示）
     */
    @TableField(exist = false)
    private String doctorName;

    /**
     * 科室名称（非数据库字段，用于展示）
     */
    @TableField(exist = false)
    private String departmentName;

    /**
     * 病房类型（非数据库字段，用于展示住院信息）
     */
    @TableField(exist = false)
    private String wardType;

    /**
     * 病房ID（非数据库字段，用于关联病房信息）
     */
    @TableField(exist = false)
    private Long wardId;

    /**
     * 病房状态（非数据库字段，如：已满/有空位）
     */
    @TableField(exist = false)
    private String wardStatus;

    /**
     * 病房位置（非数据库字段，用于指引）
     */
    @TableField(exist = false)
    private String wardLocation;

    /**
     * 病房费用（非数据库字段，用于费用展示）
     */
    @TableField(exist = false)
    private BigDecimal wardCost;

    /**
     * 按患者ID查询医疗记录（病历）
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     *
     * @param patientId 患者ID
     * @return 医疗记录列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<MedicalRecord> getRecordByPatientId(Long patientId) {
        return List.of();
    }

    /**
     * 按患者姓名查询医疗记录（病历）
     * <p>
     * 领域方法，支持模糊匹配。实际查询逻辑由 Service 层完成。
     *
     * @param patientName 患者姓名
     * @return 医疗记录列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<MedicalRecord> getRecordByPatientName(String patientName) {
        return List.of();
    }
}
