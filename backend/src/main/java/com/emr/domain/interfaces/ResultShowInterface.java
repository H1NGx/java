package com.emr.domain.interfaces;

/**
 * 对应 UML 中的 ResultShowInterface，用于统一成功/失败结果展示语义。
 *
 * <p>该接口为整个系统中所有需要向前端返回操作结果的场景提供统一契约。
 * 所有实现了此接口的类/组件都承诺提供 {@link #showResult(String)} 方法，
 * 确保结果展示行为的一致性和可预测性。
 *
 * <p>对于需要区分成功/失败状态的场景，可使用其子接口 {@link ResultPage}，
 * 后者额外提供了带 {@code success} 标志的重载方法。
 *
 * @author EMR Team
 */
public interface ResultShowInterface {
    /**
     * 展示操作结果消息。
     *
     * @param message 结果提示信息，由前端组件负责渲染展示给用户
     */
    void showResult(String message);
}
