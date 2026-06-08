package com.emr.domain.enums;

/**
 * 药品取药状态枚举。
 *
 * <p>用于标识药品订单中药品的实际取药进度状态，粒度为单个药品而非整个订单。
 * 与 {@link com.emr.domain.enums.OrderStatus} 区分：OrderStatus 描述订单整体状态，
 * PickupStatus 描述订单内单个药品的取药情况。
 *
 * <p>典型状态流转：
 * <ul>
 *   <li>正常路径：NOT_PICKED（未取药） → READY（待取药） → PICKED（已取药）</li>
 *   <li>NOT_PICKED 表示药品尚未配好；READY 表示药品已备好等待取药；PICKED 表示患者已取走药品</li>
 * </ul>
 *
 * @author EMR Team
 */
public enum PickupStatus {
    /** 未取药 —— 药品尚未配好或尚未进入取药流程 */
    NOT_PICKED("未取药"),
    /** 待取药 —— 药品已配好，等待患者前来领取（备药就绪状态） */
    READY("待取药"),
    /** 已取药 —— 药品已被患者成功取走（终态） */
    PICKED("已取药");

    /** 状态的中文显示标签，供前端页面直接展示 */
    private final String label;

    /**
     * 构造枚举值并绑定对应的中文标签。
     *
     * @param label 中文描述文本
     */
    PickupStatus(String label) { this.label = label; }

    /**
     * 获取状态对应的中文显示标签。
     *
     * @return 中文状态描述，如 "未取药"、"待取药"、"已取药"
     */
    public String getLabel() { return label; }
}
