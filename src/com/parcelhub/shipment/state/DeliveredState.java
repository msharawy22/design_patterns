package com.parcelhub.shipment.state;

import com.parcelhub.shipment.Shipment;

import java.util.Arrays;
import java.util.List;

/** PATTERN: State — ConcreteState: delivered; returns and damage claims become possible. */
public class DeliveredState extends ShipmentState {
    @Override
    public String getName() {
        return "Delivered";
    }

    @Override
    public List<String> getAllowedActions() {
        return Arrays.asList("Start return", "File damaged/late claim");
    }

    @Override
    public boolean canStartReturn() {
        return true;
    }

    @Override
    public void markReturned(Shipment s) {
        s.transitionTo(new ReturnedState(), "return shipment delivered back to merchant", null);
    }
}
