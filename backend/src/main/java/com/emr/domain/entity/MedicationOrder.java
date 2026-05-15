package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 药品订单 (任务书类图 MedicationOrder)
 * 属性: orderId, patientId, doctorId, departmentId, pharmacyId,
 *       appointmentId, medicalRecordId, orderDate, orderPrice, totalPrice,
 *       status, pickupStatus
 * 方法: calculateTotalPrice, getOrderByPatientId, getOrderByPatientName
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("medication_orders")
public class MedicationOrder {
    @TableId(type = IdType.AUTO)
    private Long orderId;

    @TableField("patient_id")
    private Long patientId;

    @TableField("doctor_id")
    private Long doctorId;

    @TableField("department_id")
    private Long departmentId;

    @TableField("pharmacy_id")
    private Long pharmacyId;

    @TableField("appointment_id")
    private Long appointmentId;

    @TableField("medical_record_id")
    private Long medicalRecordId;

    @TableField("order_date")
    private LocalDateTime orderDate;

    @TableField("order_price")
    private Double orderPrice;

    @TableField("total_price")
    private Double totalPrice;

    private String status;

    @TableField("pickup_status")
    private String pickupStatus;

    @TableField("pickup_nurse_id")
    private Long pickupNurseId;

    @TableField("pickup_time")
    private LocalDateTime pickupTime;

    @TableField(exist = false)
    private String patientName;

    @TableField(exist = false)
    private String doctorName;

    @TableField(exist = false)
    private String departmentName;

    @TableField(exist = false)
    private String pharmacyName;

    @TableField(exist = false)
    private String pharmacyLocation;

    @TableField(exist = false)
    private String pickupNurseName;

    public BigDecimal calculateTotalPrice() {
        return totalPrice != null ? BigDecimal.valueOf(totalPrice) : BigDecimal.ZERO;
    }

    public List<MedicationOrder> getOrderByPatientId(Long patientId) {
        return List.of();
    }

    public List<MedicationOrder> getOrderByPatientName(String patientName) {
        return List.of();
    }
}
