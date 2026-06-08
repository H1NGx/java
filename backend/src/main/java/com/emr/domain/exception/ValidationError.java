package com.emr.domain.exception;

/**
 * 业务校验失败异常。
 *
 * <p>当领域对象的业务规则校验不通过时抛出。与 {@link StateTransitionError} 不同，
 * 该异常不涉及状态流转规则，而是关注字段值的合法性、数据完整性等通用业务约束。
 *
 * <p>常见触发场景：
 * <ul>
 *   <li>必填字段为空或格式不正确</li>
 *   <li>数值超出业务允许的范围（如药品剂量过大）</li>
 *   <li>关联数据不存在或已被删除（如引用了不存在的主键）</li>
 *   <li>重复提交或唯一性约束违反</li>
 * </ul>
 *
 * <p>通常由全局异常处理器映射为 HTTP 400 Bad Request 状态码返回给客户端。
 *
 * @author EMR Team
 */
public class ValidationError extends DomainError {
    /**
     * 用指定的错误信息构造校验异常。
     *
     * @param message 详细错误描述，应说明哪个字段/实体违反了哪条业务规则
     */
    public ValidationError(String message) { super(message); }
}
