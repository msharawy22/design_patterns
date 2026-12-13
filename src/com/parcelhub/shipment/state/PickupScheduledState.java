package com.parcelhub.shipment.state;

import com.parcelhub.shipment.Shipment;
import com.parcelhub.tracking.TrackingEvent;
import com.parcelhub.tracking.TrackingEventType;

import java.util.Arrays;
import java.util.List;

/** PATTERN: State — ConcreteState: waiting for the courier to collect it. */
public class PickupScheduledState extends ShipmentState {
    @Override
    public String getName() {
        return "Pickup scheduled";
    }

    @Override
    public List<String> getAllowedActions() {
        return Arrays.asList("Reprint label", "Confirm / reschedule / cancel pickup (dispatch)", "Sync tracking");
    }

    @Override
    public void generateLabel(Shipment s) {
        // reprint allowed
    }

    @Override
    public void unschedulePickup(Shipment s) {
        s.setPickupId(null);
        s.transitionTo(new LabelCreatedState(), "pickup removed", null);
    }

    @Override
    public void cancel(Shipment s, String reason) {
        throw new IllegalTransitionException("Cancel the pickup " + s.getPickupId() + " first, then cancel the shipment.");
    }

    @Override
    public void onTrackingEvent(Shipment s, TrackingEvent e) {
        s.recordEvent(e);
        if (e.getType() == TrackingEventType.PICKED_UP) {
            s.transitionTo(new InTransitState(), "collected by courier", e);
        } else {
            s.notifyScanOnly(e);
        }
    }
}
