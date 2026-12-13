package com.parcelhub.tracking;

/** The platform's normalized scan codes (every vendor code is adapted to one of these). */
public enum TrackingEventType {
    PICKED_UP("Picked up"),
    IN_TRANSIT("In transit"),
    ARRIVED_AT_HUB("Arrived at hub"),
    OUT_FOR_DELIVERY("Out for delivery"),
    DELIVERED("Delivered"),
    EXCEPTION("Delivery exception"),
    EXCEPTION_RESOLVED("Exception resolved");

    private final String label;

    TrackingEventType(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
