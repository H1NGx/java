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
 * 预约挂号实体类
 * <p>
 * 对应数据库表 appointments，记录患者的预约挂号信息。
 * 预约是患者就诊的入口：患者选择科室和医生预约后，状态从"待就诊"-> 报到 -> 就诊 -> 完成。
 * (任务书类图 Appointment)
 * <p>
 * 核心属性: appointmentId（主键）, patientId, doctorId, departmentId,
 *           appointmentDate, status
 * <p>
 * 业务方法: updateStatus（更新预约状态）,
 *           getAppointmentByPatientId（按患者查询预约）,
 *           getAppointmentByDoctorIdAndDate（按医生和日期查询预约）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("appointments")
public class Appointment {

    /**
     * 预约主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long appointmentId;

    /**
     * 预约患者ID，关联 patients 表
     */
    @TableField("patient_id")
    private Long patientId;

    /**
     * 预约医生ID，关联 doctors 表
     */
    @TableField("doctor_id")
    private Long doctorId;

    /**
     * 预约科室ID，关联 department 表
     */
    @TableField("department_id")
    private Long departmentId;

    /**
     * 预约日期时间，记录患者选择的就诊时间
     */
    @TableField("appointment_date")
    private LocalDateTime appointmentDate;

    /**
     * 预约状态（如：待就诊、已就诊、已取消）
     */
    private String status;

    // ===== 以下字段为数据库表中不存在的临时展示字段 =====

    /**
     * 预约具体时间（非数据库字段，与 appointmentDate 配合使用）
     */
    @TableField(exist = false)
    private LocalDateTime appointmentTime;

    /**
     * 患者姓名（非数据库字段，用于列表展示）
     */
    @TableField(exist = false)
    private String patientName;

    /**
     * 医生姓名（非数据库字段，用于列表展示）
     */
    @TableField(exist = false)
    private String doctorName;

    /**
     * 科室名称（非数据库字段，用于列表展示）
     */
    @TableField(exist = false)
    private String departmentName;

    /**
     * 科室位置（非数据库字段，用于引导患者就诊）
     */
    @TableField(exist = false)
    private String departmentLocation;

    /**
     * 病房ID（非数据库字段，用于关联入院信息）
     */
    @TableField(exist = false)
    private Long wardId;

    /**
     * 患者性别（非数据库字段，用于展示）
     */
    @TableField(exist = false)
    private String patientGender;

    /**
     * 患者年龄（非数据库字段，用于展示）
     */
    @TableField(exist = false)
    private Integer patientAge;

    /**
     * 患者联系电话（非数据库字段，用于展示）
     */
    @TableField(exist = false)
    private String patientContact;

    /**
     * 报到记录ID（非数据库字段，关联 check_in_records 表）
     */
    @TableField(exist = false)
    private Long checkInId;

    /**
     * 排队序号（非数据库字段，报到后分配的候诊序号）
     */
    @TableField(exist = false)
    private Integer sequenceNo;

    /**
     * 报到时间（非数据库字段，患者到院报到的时间）
     */
    @TableField(exist = false)
    private LocalDateTime checkInTime;

    /**
     * 报到状态（非数据库字段，如：已报到、未报到）
     */
    @TableField(exist = false)
    private String checkInStatus;

    /**
     * 护士姓名（非数据库字段，负责报到的护士）
     */
    @TableField(exist = false)
    private String nurseName;

    /**
     * 是否已有病历（非数据库字段，标识该预约是否已生成医疗记录）
     */
    @TableField(exist = false)
    private Boolean hasMedicalRecord;

    /**
     * 更新预约状态
     * <p>
     * 业务中预约状态流转：待就诊 -> 已就诊 / 已取消。
     *
     * @param appointmentId 预约ID
     * @param status        新状态值
     */
    public void updateStatus(Long appointmentId, String status) {
        this.appointmentId = appointmentId;
        this.status = status;
    }

    /**
     * 按患者ID查询预约列表
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     *
     * @param patientId 患者ID
     * @return 预约列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<Appointment> getAppointmentByPatientId(Long patientId) {
        return List.of();
    }

    /**
     * 按医生ID和日期查询预约列表
     * <p>
     * 领域方法，用于医生查看自己某天的预约情况。
     * 实际查询逻辑由 Service 层完成。
     *
     * @param doctorId 医生ID
     * @param date     日期字符串
     * @return 预约列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<Appointment> getAppointmentByDoctorIdAndDate(Long doctorId, String date) {
        return List.of();
    }
}
