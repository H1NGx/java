package com.emr.domain.enums;

public enum AdmissionStatus {
    ADMITTED("住院中"),
    DISCHARGED("已出院");

    private final String label;

    AdmissionStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
