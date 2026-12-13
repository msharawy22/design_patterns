package com.parcelhub.shipment.state;

import java.util.Collections;
import java.util.List;

/** PATTERN: State — ConcreteState (terminal): goods came back to the merchant. */
public class ReturnedState extends ShipmentState {
    @Override
    public String getName() {
        return "Returned";
    }

    @Override
    public List<String> getAllowedActions() {
        return Collections.singletonList("File damaged claim");
    }

    @Override
    public boolean isTerminal() {
        return true;
    }
}
