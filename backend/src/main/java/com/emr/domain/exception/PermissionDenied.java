package com.emr.domain.exception;

/**
 * 权限不足异常。
 *
 * <p>当用户尝试执行其角色无权限的操作时抛出。常见触发场景：
 * <ul>
 *   <li>普通患者试图访问管理端接口</li>
 *   <li>医生试图修改不属于其科室的患者数据</li>
 *   <li>未登录用户访问需要认证的资源</li>
 * </ul>
 *
 * <p>该异常通常由全局异常处理器映射为 HTTP 403 Forbidden 状态码返回给客户端。
 *
 * @author EMR Team
 */
public class PermissionDenied extends DomainError {
    /**
     * 用指定的错误信息构造权限异常。
     *
     * @param message 详细错误描述，应说明用户身份和缺失的具体权限
     */
    public PermissionDenied(String message) { super(message); }
}
