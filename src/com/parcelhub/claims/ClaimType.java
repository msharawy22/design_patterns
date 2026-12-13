package com.parcelhub.claims;

public enum ClaimType {
    DAMAGED("Damaged parcel"),
    LOST("Lost parcel"),
    LATE("Late delivery (shipping refund)");

    private final String label;

    ClaimType(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
