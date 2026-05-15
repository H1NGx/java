package com.emr.domain.enums;

public enum PickupStatus {
    NOT_PICKED("未取药"),
    READY("待取药"),
    PICKED("已取药");

    private final String label;

    PickupStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
