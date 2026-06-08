package com.emr.domain.exception;

/**
 * 状态流转违反规则异常。
 *
 * <p>当系统检测到不合法的状态变更时抛出。领域模型中的枚举状态定义了严格的流转规则，
 * 例如预约状态只能按 CREATED → CONFIRMED → COMPLETED 方向推进，住院状态
 * 只能从 ADMITTED 流转到 DISCHARGED。任何违反这些规则的尝试都会触发此异常。
 *
 * <p>该异常有助于在开发阶段及早发现状态机逻辑错误，
 * 同时在生产环境中防止数据进入不一致的中间状态。
 * 通常由全局异常处理器映射为 HTTP 400 Bad Request 或 409 Conflict 返回给客户端。
 *
 * @author EMR Team
 */
public class StateTransitionError extends DomainError {
    /**
     * 用指定的错误信息构造状态流转异常。
     *
     * @param message 详细错误描述，应说明当前状态、目标状态以及被违反的流转规则
     */
    public StateTransitionError(String message) { super(message); }
}
