package com.emr.domain.exception;

/**
 * 领域层异常基类。
 *
 * <p>所有领域层业务异常的公共父类，继承自 {@link RuntimeException}（非受检异常）。
 * 使用非受检异常可以避免在领域服务接口方法签名中声明大量受检异常，
 * 同时由 Spring 全局异常处理器统一捕获并转换为标准 HTTP 错误响应。
 *
 * <p>子类包括：
 * <ul>
 *   <li>{@link PermissionDenied} —— 权限不足异常</li>
 *   <li>{@link StateTransitionError} —— 状态流转规则违反异常</li>
 *   <li>{@link ValidationError} —— 业务校验失败异常</li>
 * </ul>
 *
 * <p>不建议直接使用此类，应根据异常语义选择具体的子类抛出。
 *
 * @author EMR Team
 */
public class DomainError extends RuntimeException {
    /**
     * 用指定的错误信息构造领域异常。
     *
     * @param message 详细错误描述，应清晰说明业务上下文和出错原因
     */
    public DomainError(String message) { super(message); }
}
