package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 报到登记记录实体类
 * <p>
 * 对应数据库表 check_in_records，记录患者到院后的报到信息。
 * 患者预约后，在就诊当天到达医院时，由护士进行报到登记，
 * 系统分配排队序号（sequenceNo），患者按序号候诊。
 * <p>
 * 核心属性: checkInId（主键）, appointmentId（关联预约）, patientId, doctorId,
 *           nurseId（登记护士）, checkInDate（报到日期）, sequenceNo（排队序号）,
 *           checkInTime（报到时间）, status（报到状态）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("check_in_records")
public class CheckInRecord {

    /**
     * 报到记录主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long checkInId;

    /**
     * 关联的预约ID，关联 appointments 表
     */
    @TableField("appointment_id")
    private Long appointmentId;

    /**
     * 报到患者ID，关联 patients 表
     */
    @TableField("patient_id")
    private Long patientId;

    /**
     * 预约的医生ID，关联 doctors 表
     */
    @TableField("doctor_id")
    private Long doctorId;

    /**
     * 办理报到的护士ID，关联 nurses 表
     */
    @TableField("nurse_id")
    private Long nurseId;

    /**
     * 报到日期（到院日期）
     */
    @TableField("check_in_date")
    private LocalDate checkInDate;

    /**
     * 排队序号，系统按当天该医生的报到顺序自动分配，用于候诊叫号
     */
    @TableField("sequence_no")
    private Integer sequenceNo;

    /**
     * 具体报到时间（精确到秒）
     */
    @TableField("check_in_time")
    private LocalDateTime checkInTime;

    /**
     * 报到状态（如：已报到、已就诊、已过号）
     */
    private String status;
}
