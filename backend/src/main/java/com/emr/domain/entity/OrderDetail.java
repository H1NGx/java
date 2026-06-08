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
 * 订单详情实体类
 * <p>
 * 对应数据库表 order_detail，记录处方单中每种药品的具体信息。
 * 一个处方单（MedicationOrder）可以包含多条订单详情，每条对应一种药品。
 * 小计金额 = 药品单价 x 数量。
 * (任务书类图 OrderDetail)
 * <p>
 * 核心属性: detailId（主键）, orderId（关联处方单）, medicationId（关联药品）,
 *           quantity（数量）, subtotal（小计金额）
 * <p>
 * 业务方法: createOrderDetail（创建订单详情）, getDetailByOrderId（按订单查询详情）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("order_detail")
public class OrderDetail {

    /**
     * 订单详情主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long detailId;

    /**
     * 所属订单ID，关联 medication_orders 表
     */
    @TableField("order_id")
    private Long orderId;

    /**
     * 药品ID，关联 medications 表
     */
    @TableField("medication_id")
    private Long medicationId;

    /**
     * 药品数量
     */
    private Integer quantity;

    /**
     * 该药品的小计金额（单价 x 数量）
     */
    private BigDecimal subtotal;

    // ===== 以下字段为数据库表中不存在的临时展示字段 =====

    /**
     * 药品名称（非数据库字段，用于列表展示）
     */
    @TableField(exist = false)
    private String medicationName;

    /**
     * 药品单价（非数据库字段，用于展示）
     */
    @TableField(exist = false)
    private BigDecimal price;

    /**
     * 药品规格（非数据库字段，用于展示，如：10mg/片）
     */
    @TableField(exist = false)
    private String specification;

    /**
     * 创建订单详情
     * <p>
     * 根据订单ID、药品ID、数量和单价创建一个订单详情记录。
     * 小计金额自动计算为：单价 x 数量。
     *
     * @param orderId      订单ID
     * @param medicationId 药品ID
     * @param quantity     数量
     * @param unitPrice    药品单价
     * @return 新创建的 OrderDetail 对象
     */
    public OrderDetail createOrderDetail(Long orderId, Long medicationId,
                                          Integer quantity, BigDecimal unitPrice) {
        OrderDetail detail = new OrderDetail();
        detail.setOrderId(orderId);
        detail.setMedicationId(medicationId);
        detail.setQuantity(quantity);
        detail.setSubtotal(unitPrice.multiply(BigDecimal.valueOf(quantity)));
        return detail;
    }

    /**
     * 按订单ID查询订单详情列表
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     *
     * @param orderId 订单ID
     * @return 订单详情列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<OrderDetail> getDetailByOrderId(Long orderId) {
        return List.of();
    }
}
