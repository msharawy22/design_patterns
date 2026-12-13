package com.parcelhub.shipment.state;

import com.parcelhub.core.DataStore;
import com.parcelhub.shipment.Shipment;

import java.util.Arrays;
import java.util.List;

/** PATTERN: State — ConcreteState: booked with a reserved service, no label yet. */
public class CreatedState extends ShipmentState {
    @Override
    public String getName() {
        return "Created";
    }

    @Override
    public List<String> getAllowedActions() {
        return Arrays.asList("Print label", "Cancel");
    }

    @Override
    public void generateLabel(Shipment s) {
        s.markLabelCreated(DataStore.getInstance().now());
        s.transitionTo(new LabelCreatedState(), "label generated", null);
    }

    @Override
    public void cancel(Shipment s, String reason) {
        s.transitionTo(new CancelledState(), reason, null);
    }
}
