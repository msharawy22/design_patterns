package com.parcelhub.shipment.state;

import java.util.Collections;
import java.util.List;

/** PATTERN: State — ConcreteState (terminal). */
public class CancelledState extends ShipmentState {
    @Override
    public String getName() {
        return "Cancelled";
    }

    @Override
    public List<String> getAllowedActions() {
        return Collections.singletonList("Repeat shipment");
    }

    @Override
    public boolean isTerminal() {
        return true;
    }
}
