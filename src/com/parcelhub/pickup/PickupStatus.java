package com.parcelhub.pickup;

public enum PickupStatus {
    REQUESTED("Requested"),
    CONFIRMED("Confirmed"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    private final String label;

    PickupStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
