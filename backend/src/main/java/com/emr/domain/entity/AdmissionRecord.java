package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 入院记录实体类
 * <p>
 * 对应数据库表 admission_records，记录患者住院治疗的信息。
 * 当医生认为患者需要住院治疗时创建，记录入院时间、分配的病房、入院原因等。
 * 出院时更新出院时间和状态。
 * (任务书类图 AdmissionRecord)
 * <p>
 * 核心属性: admissionId（主键）, patientId, wardId, appointmentId,
 *           admissionDate（入院时间）, dischargeDate（出院时间）,
 *           admissionReason（入院原因）, status（住院中/已出院）
 * <p>
 * 业务方法: completeDischarge（完成出院）, getAdmissionByPatientId（按患者查询入院记录）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("admission_records")
public class AdmissionRecord {

    /**
     * 入院记录主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long admissionId;

    /**
     * 患者ID，关联 patients 表
     */
    @TableField("patient_id")
    private Long patientId;

    /**
     * 分配的病房ID，关联 wards 表
     */
    @TableField("ward_id")
    private Long wardId;

    /**
     * 关联的预约ID，关联 appointments 表
     */
    @TableField("appointment_id")
    private Long appointmentId;

    /**
     * 入院日期时间
     */
    @TableField("admission_date")
    private LocalDateTime admissionDate;

    /**
     * 出院日期时间（住院期间为 null）
     */
    @TableField("discharge_date")
    private LocalDateTime dischargeDate;

    /**
     * 入院原因，医生对患者需要住院的判断说明
     */
    @TableField("admission_reason")
    private String admissionReason;

    /**
     * 入院状态（如：住院中、已出院）
     */
    private String status;

    // ===== 以下字段为数据库表中不存在的临时展示字段 =====

    /**
     * 患者姓名（非数据库字段，用于列表展示）
     */
    @TableField(exist = false)
    private String patientName;

    /**
     * 病房类型（非数据库字段，用于展示，如：普通病房、ICU）
     */
    @TableField(exist = false)
    private String wardType;

    /**
     * 病房位置（非数据库字段，用于展示）
     */
    @TableField(exist = false)
    private String wardLocation;

    /**
     * 主治医生姓名（非数据库字段，用于展示）
     */
    @TableField(exist = false)
    private String doctorName;

    /**
     * 负责护士姓名列表（非数据库字段，逗号分隔多个姓名）
     */
    @TableField(exist = false)
    private String nurseNames;

    /**
     * 完成出院手续
     * <p>
     * 设置出院日期和状态为"已出院"，表示患者已结束住院治疗。
     *
     * @param admissionId   入院记录ID
     * @param dischargeDate 出院日期时间
     */
    public void completeDischarge(Long admissionId, LocalDateTime dischargeDate) {
        this.admissionId = admissionId;
        this.dischargeDate = dischargeDate;
        this.status = "已出院";
    }

    /**
     * 按患者ID查询入院记录
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     *
     * @param patientId 患者ID
     * @return 入院记录列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<AdmissionRecord> getAdmissionByPatientId(Long patientId) {
        return List.of();
    }
}
