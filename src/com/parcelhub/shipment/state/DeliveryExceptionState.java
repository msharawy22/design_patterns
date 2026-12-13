package com.parcelhub.shipment.state;

import com.parcelhub.shipment.Shipment;
import com.parcelhub.tracking.TrackingEvent;

import java.util.Arrays;
import java.util.List;

/** PATTERN: State — ConcreteState: something went wrong (failed attempt, damage, lost...). */
public class DeliveryExceptionState extends ShipmentState {
    @Override
    public String getName() {
        return "Exception";
    }

    @Override
    public List<String> getAllowedActions() {
        return Arrays.asList("Sync tracking", "Resolve exception (dispatch)", "File lost/damaged/late claim");
    }

    @Override
    public void onTrackingEvent(Shipment s, TrackingEvent e) {
        s.recordEvent(e);
        switch (e.getType()) {
            case EXCEPTION_RESOLVED:
                s.transitionTo(new InTransitState(), e.getDetail(), e);
                break;
            case OUT_FOR_DELIVERY:
                s.transitionTo(new OutForDeliveryState(), e.getDetail(), e);
                break;
            case DELIVERED:
                s.transitionTo(new DeliveredState(), e.getDetail(), e);
                break;
            default:
                s.notifyScanOnly(e);
        }
    }
}
