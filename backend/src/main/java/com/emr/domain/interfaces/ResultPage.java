package com.emr.domain.interfaces;

/**
 * 兼容旧代码的结果页面接口；语义与 UML 中 ResultShowInterface 一致。
 */
public interface ResultPage extends ResultShowInterface {
    void showResult(boolean success, String message);

    @Override
    default void showResult(String message) {
        showResult(true, message);
    }
}
