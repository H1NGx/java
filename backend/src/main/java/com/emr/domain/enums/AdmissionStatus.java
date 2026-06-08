package com.emr.domain.enums;

/**
 * 住院状态枚举。
 *
 * <p>用于标识患者当前的住院状态，贯穿入院登记到出院结算的完整住院流程。
 * 状态流转方向：ADMITTED（住院中） → DISCHARGED（已出院），不支持逆向流转。
 *
 * <p>使用示例：
 * <pre>{@code
 * AdmissionStatus status = AdmissionStatus.ADMITTED;
 * String displayName = status.getLabel(); // 返回 "住院中"
 * }</pre>
 *
 * @author EMR Team
 */
public enum AdmissionStatus {
    /** 住院中 —— 患者已办理入院手续，当前正在住院治疗期间 */
    ADMITTED("住院中"),
    /** 已出院 —— 患者已完成出院结算，治疗周期结束 */
    DISCHARGED("已出院");

    /** 状态的中文显示标签，供前端页面直接展示 */
    private final String label;

    /**
     * 构造枚举值并绑定对应的中文标签。
     *
     * @param label 中文描述文本
     */
    AdmissionStatus(String label) { this.label = label; }

    /**
     * 获取状态对应的中文显示标签。
     *
     * @return 中文状态描述，如 "住院中"、"已出院"
     */
    public String getLabel() { return label; }
}
