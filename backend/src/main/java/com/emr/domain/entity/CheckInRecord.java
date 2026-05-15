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

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("check_in_records")
public class CheckInRecord {
    @TableId(type = IdType.AUTO)
    private Long checkInId;

    @TableField("appointment_id")
    private Long appointmentId;

    @TableField("patient_id")
    private Long patientId;

    @TableField("doctor_id")
    private Long doctorId;

    @TableField("nurse_id")
    private Long nurseId;

    @TableField("check_in_date")
    private LocalDate checkInDate;

    @TableField("sequence_no")
    private Integer sequenceNo;

    @TableField("check_in_time")
    private LocalDateTime checkInTime;

    private String status;
}
