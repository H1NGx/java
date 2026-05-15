package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 药品订单 (文档 图41: MedicationOrder)
 * 属性: orderId, patientId, doctorId, departmentId, pharmacyId,
 *       orderDate, orderPrice, totalPrice, status
 * 方法: calculateTotalPrice, getOrderByPatientId, getOrderByPatientName
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("medication_orders")
public class MedicationOrder {
    @TableId(type = IdType.AUTO)
    private Long orderId;
    private Long patientId;
    private Long doctorId;
    private Long departmentId;
    private Long pharmacyId;
    private LocalDateTime orderDate;
    private Double orderPrice;
    private Double totalPrice;
    private String status;
    private String pickupStatus;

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
