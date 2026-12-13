package com.parcelhub.shipment.state;

import com.parcelhub.shipment.Shipment;
import com.parcelhub.tracking.TrackingEvent;

import java.util.List;

/**
 * PATTERN: State (Behavioral) — State.
 * <p>
 * What may happen to a shipment depends entirely on where it is in its lifecycle: a label can
 * only be printed once, a pickup can only be booked for a labelled parcel, a return can only
 * start after delivery, and courier scans move the parcel forward differently in each stage.
 * Instead of large switch statements in Shipment, each stage is a class that implements only
 * the operations valid in that stage; everything else is rejected here by default.
 */
public abstract class ShipmentState {

    public abstract String getName();

    /** Operations a user can perform in this state (shown in the GUI). */
    public abstract List<String> getAllowedActions();

    public boolean isTerminal() {
        return false;
    }

    public boolean canStartReturn() {
        return false;
    }

    public void generateLabel(Shipment s) {
        throw reject("print a label");
    }

    public void schedulePickup(Shipment s, String pickupId) {
        throw reject("schedule a pickup");
    }

    public void unschedulePickup(Shipment s) {
        throw reject("remove the pickup");
    }

    public void cancel(Shipment s, String reason) {
        throw reject("cancel the shipment");
    }

    public void markReturned(Shipment s) {
        throw reject("mark as returned");
    }

    /** Default: keep the scan for the timeline but do not change status. */
    public void onTrackingEvent(Shipment s, TrackingEvent e) {
        s.recordEvent(e);
        s.notifyScanOnly(e);
    }

    protected IllegalTransitionException reject(String action) {
        return new IllegalTransitionException("Cannot " + action + " while the shipment is '" + getName() + "'.");
    }

    @Override
    public String toString() {
        return getName();
    }
}
