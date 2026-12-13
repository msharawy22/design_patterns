package com.parcelhub.returns;

public enum ReturnStatus {
    REQUESTED("Requested"),
    APPROVED("Approved - label issued"),
    REJECTED("Rejected"),
    COMPLETED("Completed");

    private final String label;

    ReturnStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
