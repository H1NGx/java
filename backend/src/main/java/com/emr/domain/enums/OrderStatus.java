package com.emr.domain.enums;

/**
 * 药品订单状态枚举。
 *
 * <p>用于标识药房药品订单的当前处理状态，涵盖从创建到完成或取消的完整生命周期。
 * 典型状态流转：
 * <ul>
 *   <li>正常路径：PENDING（待取药） → COMPLETED（已完成）</li>
 *   <li>取消路径：PENDING → CANCELLED（已取消）</li>
 * </ul>
 * COMPLETED 和 CANCELLED 均为终态。
 *
 * @author EMR Team
 */
public enum OrderStatus {
    /** 待取药 —— 药品订单已生成，但患者尚未取药（默认初始状态） */
    PENDING("待取药"),
    /** 已取消 —— 药品订单被取消，不再需要取药 */
    CANCELLED("已取消"),
    /** 已完成 —— 药品订单已完成，患者已取走药品 */
    COMPLETED("已完成");

    /** 状态的中文显示标签，供前端页面直接展示 */
    private final String label;

    /**
     * 构造枚举值并绑定对应的中文标签。
     *
     * @param label 中文描述文本
     */
    OrderStatus(String label) { this.label = label; }

    /**
     * 获取状态对应的中文显示标签。
     *
     * @return 中文状态描述，如 "待取药"、"已取消"、"已完成"
     */
    public String getLabel() { return label; }
}
