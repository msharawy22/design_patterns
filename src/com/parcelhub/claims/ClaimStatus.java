package com.parcelhub.claims;

public enum ClaimStatus {
    SUBMITTED("Submitted"),
    APPROVED("Approved"),
    PENDING_REVIEW("Pending review"),
    REJECTED("Rejected");

    private final String label;

    ClaimStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
