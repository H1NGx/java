package com.emr.domain.enums;

/**
 * 预约状态枚举。
 *
 * <p>用于标识患者门诊预约的当前生命周期状态，覆盖从预约创建到就诊完成或取消的全流程。
 * 典型状态流转：
 * <ul>
 *   <li>正常路径：CREATED（待就诊） → CONFIRMED（已确认） → COMPLETED（已完成）</li>
 *   <li>取消路径：CREATED → CANCELLED，或 CONFIRMED → CANCELLED</li>
 * </ul>
 * COMPLETED 和 CANCELLED 均为终态，不可再流转。
 *
 * @author EMR Team
 */
public enum AppointmentStatus {
    /** 待就诊 —— 预约刚创建，等待患者或系统确认 */
    CREATED("待就诊"),
    /** 已确认 —— 预约已得到确认，患者将在约定时间来院就诊 */
    CONFIRMED("已确认"),
    /** 已完成 —— 门诊就诊流程已结束，患者已离院 */
    COMPLETED("已完成"),
    /** 已取消 —— 预约被患者或系统主动取消 */
    CANCELLED("已取消");

    /** 状态的中文显示标签，供前端页面直接展示 */
    private final String label;

    /**
     * 构造枚举值并绑定对应的中文标签。
     *
     * @param label 中文描述文本
     */
    AppointmentStatus(String label) { this.label = label; }

    /**
     * 获取状态对应的中文显示标签。
     *
     * @return 中文状态描述，如 "待就诊"、"已确认"
     */
    public String getLabel() { return label; }
}
