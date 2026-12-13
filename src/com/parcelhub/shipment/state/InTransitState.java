package com.parcelhub.shipment.state;

import com.parcelhub.shipment.Shipment;
import com.parcelhub.tracking.TrackingEvent;

import java.util.Arrays;
import java.util.List;

/** PATTERN: State — ConcreteState: moving through the courier network. */
public class InTransitState extends ShipmentState {
    @Override
    public String getName() {
        return "In transit";
    }

    @Override
    public List<String> getAllowedActions() {
        return Arrays.asList("Sync tracking", "Report exception (dispatch)", "File late/lost claim");
    }

    @Override
    public void onTrackingEvent(Shipment s, TrackingEvent e) {
        s.recordEvent(e);
        switch (e.getType()) {
            case OUT_FOR_DELIVERY:
                s.transitionTo(new OutForDeliveryState(), e.getDetail(), e);
                break;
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
