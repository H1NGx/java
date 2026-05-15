package com.emr.domain.enums;

public enum OrderStatus {
    PENDING("待取药"),
    CANCELLED("已取消"),
    COMPLETED("已完成");

    private final String label;

    OrderStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
