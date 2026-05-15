package com.emr.application.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ActionResult {
    private boolean success;
    private String message;
    private Map<String, Object> payload;

    public static ActionResult ok(String message) {
        return new ActionResult(true, message, null);
    }

    public static ActionResult ok(String message, Map<String, Object> payload) {
        return new ActionResult(true, message, payload);
    }

    public static ActionResult fail(String message) {
        return new ActionResult(false, message, null);
    }
}
