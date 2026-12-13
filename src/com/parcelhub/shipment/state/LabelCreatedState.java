package com.parcelhub.shipment.state;

import com.parcelhub.shipment.Shipment;

import java.util.Arrays;
import java.util.List;

/** PATTERN: State — ConcreteState: label printed, waiting for a pickup booking. */
public class LabelCreatedState extends ShipmentState {
    @Override
    public String getName() {
        return "Label created";
    }

    @Override
    public List<String> getAllowedActions() {
        return Arrays.asList("Reprint label", "Request pickup", "Cancel");
    }

    /** Reprinting is allowed and does not change state. */
    @Override
    public void generateLabel(Shipment s) {
        // no transition: label already exists
    }

    @Override
    public void schedulePickup(Shipment s, String pickupId) {
        s.setPickupId(pickupId);
        s.transitionTo(new PickupScheduledState(), "pickup " + pickupId, null);
    }

    @Override
    public void cancel(Shipment s, String reason) {
        s.transitionTo(new CancelledState(), reason, null);
    }
}
