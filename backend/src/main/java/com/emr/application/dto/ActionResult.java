package com.emr.application.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.util.Map;

/**
 * 统一响应结果类，用于封装后端接口返回给前端的标准 JSON 响应体。
 *
 * 使用场景：每一个 Controller 接口都返回 ActionResult 对象，
 * 前端通过 success 字段判断请求是否成功，通过 message 获取提示信息，
 * 通过 payload 获取业务数据。
 *
 * 该类使用 Lombok 注解自动生成 getter/setter 以及全参/无参构造器，
 * 同时提供了静态工厂方法 ok() 和 fail() 来快速构建成功/失败响应。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ActionResult {

    /** 请求是否成功：true 表示业务处理成功，false 表示失败 */
    private boolean success;

    /** 提示信息：成功时返回 "操作成功" 等消息，失败时返回错误原因描述 */
    private String message;

    /**
     * 业务数据负载（可为 null）。
     * Key 为数据字段名（如 "user", "list"），Value 为对应的数据对象。
     * 当不需要返回数据时（例如失败响应），该字段为 null。
     */
    private Map<String, Object> payload;

    /**
     * 构建一个成功响应（无业务数据）。
     *
     * @param message 成功提示信息，例如 "登录成功"
     * @return 包含成功状态和提示信息的 ActionResult
     */
    public static ActionResult ok(String message) {
        return new ActionResult(true, message, null);
    }

    /**
     * 构建一个成功响应（携带业务数据）。
     *
     * @param message 成功提示信息，例如 "查询成功"
     * @param payload 业务数据键值对，例如 Map.of("users", userList)
     * @return 包含成功状态、提示信息和业务数据的 ActionResult
     */
    public static ActionResult ok(String message, Map<String, Object> payload) {
        return new ActionResult(true, message, payload);
    }

    /**
     * 构建一个失败响应。
     *
     * @param message 失败原因描述，例如 "用户名或密码错误"
     * @return 包含失败状态和错误信息的 ActionResult
     */
    public static ActionResult fail(String message) {
        return new ActionResult(false, message, null);
    }
}
