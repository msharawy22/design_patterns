package com.parcelhub.shipment.observer;

import com.parcelhub.shipment.Shipment;
import com.parcelhub.tracking.TrackingEvent;

/** The data pushed to observers on every change. */
public class ShipmentUpdate {
    private final Shipment shipment;
    private final String previousState;
    private final String newState;
    private final TrackingEvent event;
    private final String reason;

    public ShipmentUpdate(Shipment shipment, String previousState, String newState, TrackingEvent event, String reason) {
        this.shipment = shipment;
        this.previousState = previousState;
        this.newState = newState;
        this.event = event;
        this.reason = reason;
    }

    public boolean isStateChange() {
        return !previousState.equals(newState);
    }

    public Shipment getShipment() { return shipment; }
    public String getPreviousState() { return previousState; }
    public String getNewState() { return newState; }
    public TrackingEvent getEvent() { return event; }
    public String getReason() { return reason; }
}
