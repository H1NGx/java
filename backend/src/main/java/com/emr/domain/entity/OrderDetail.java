package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 订单详情 (任务书类图 OrderDetail)
 * 属性: detailId, orderId, medicationId, quantity, subtotal
 * 方法: createOrderDetail, getDetailByOrderId
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("order_detail")
public class OrderDetail {
    @TableId(type = IdType.AUTO)
    private Long detailId;

    @TableField("order_id")
    private Long orderId;

    @TableField("medication_id")
    private Long medicationId;

    private Integer quantity;
    private BigDecimal subtotal;

    @TableField(exist = false)
    private String medicationName;

    @TableField(exist = false)
    private BigDecimal price;

    @TableField(exist = false)
    private String specification;

    public OrderDetail createOrderDetail(Long orderId, Long medicationId,
                                          Integer quantity, BigDecimal unitPrice) {
        OrderDetail detail = new OrderDetail();
        detail.setOrderId(orderId);
        detail.setMedicationId(medicationId);
        detail.setQuantity(quantity);
        detail.setSubtotal(unitPrice.multiply(BigDecimal.valueOf(quantity)));
        return detail;
    }

    public List<OrderDetail> getDetailByOrderId(Long orderId) {
        return List.of();
    }
}
