package com.emr.domain.interfaces;

/**
 * 兼容旧代码的结果页面接口；语义与 UML 中 ResultShowInterface 一致。
 *
 * <p>该接口继承 {@link ResultShowInterface}，并扩展了带成功/失败标志的结果展示方法。
 * 保留此接口是为了兼容旧版代码中直接引用 {@code ResultPage} 类型的地方。
 * 新代码应优先使用 {@link ResultShowInterface} 以保持与 UML 设计一致。
 *
 * <p>与 ResultShowInterface 的区别在于：
 * <ul>
 *   <li>{@link ResultShowInterface#showResult(String)} 仅显示消息文本</li>
 *   <li>{@link #showResult(boolean, String)} 额外携带成功/失败布尔标志，
 *       便于前端根据结果状态显示不同颜色或图标（绿色成功/红色失败）</li>
 * </ul>
 *
 * <p>默认的 {@code showResult(String)} 实现将单参数调用委托为
 * {@code showResult(true, message)}，表示在不指定状态时默认展示为成功结果。
 *
 * @author EMR Team
 */
public interface ResultPage extends ResultShowInterface {
    /**
     * 展示操作结果，同时携带成功/失败标志和结果消息。
     *
     * @param success true 表示操作成功，false 表示操作失败
     * @param message 结果提示信息，用于前端页面展示
     */
    void showResult(boolean success, String message);

    /**
     * 展示操作结果（默认标记为成功）。
     *
     * <p>该方法将单参数调用委托为 {@code showResult(true, message)}，
     * 适用于明确知道操作成功、只需展示提示信息的场景。
     *
     * @param message 结果提示信息，用于前端页面展示
     */
    @Override
    default void showResult(String message) {
        showResult(true, message);
    }
}
