package com.parcelhub.carrier;

/** How the simulated courier will behave for a shipment (used to demonstrate every workflow). */
public enum SimulationProfile {
    ON_TIME("On time"),
    LATE("Late delivery"),
    EXCEPTION_RESOLVED("Failed attempt, then delivered"),
    LOST("Lost at hub");

    private final String label;

    SimulationProfile(String label) {
        this.label = label;
    }

    /** Default profile chosen from the tracking number so different parcels behave differently. */
    public static SimulationProfile fromTrackingNumber(String trackingNumber) {
        int bucket = Math.abs(trackingNumber.hashCode()) % 10;
        if (bucket <= 5) return ON_TIME;
        if (bucket <= 7) return LATE;
        if (bucket == 8) return EXCEPTION_RESOLVED;
        return LOST;
    }

    @Override
    public String toString() {
        return label;
    }
}
