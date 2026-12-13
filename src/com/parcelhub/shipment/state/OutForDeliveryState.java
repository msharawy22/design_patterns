package com.parcelhub.shipment.state;

import com.parcelhub.shipment.Shipment;
import com.parcelhub.tracking.TrackingEvent;

import java.util.Arrays;
import java.util.List;

/** PATTERN: State — ConcreteState: on the courier's van today. */
public class OutForDeliveryState extends ShipmentState {
    @Override
    public String getName() {
        return "Out for delivery";
    }

    @Override
    public List<String> getAllowedActions() {
        return Arrays.asList("Sync tracking", "Report exception (dispatch)");
    }

    @Override
    public void onTrackingEvent(Shipment s, TrackingEvent e) {
        s.recordEvent(e);
        switch (e.getType()) {
            case DELIVERED:
                s.transitionTo(new DeliveredState(), e.getDetail(), e);
                break;
            case EXCEPTION:
                s.transitionTo(new DeliveryExceptionState(), e.getDetail(), e);
                break;
            default:
                s.notifyScanOnly(e);
        }
    }
}
