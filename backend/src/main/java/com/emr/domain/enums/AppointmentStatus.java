package com.emr.domain.enums;

public enum AppointmentStatus {
    CREATED("待就诊"),
    CONFIRMED("已确认"),
    COMPLETED("已完成"),
    CANCELLED("已取消");

    private final String label;

    AppointmentStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
