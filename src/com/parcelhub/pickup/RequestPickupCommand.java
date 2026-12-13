package com.parcelhub.pickup;

import com.parcelhub.shipment.Shipment;

import java.time.LocalDate;
import java.util.List;

/** PATTERN: Command — ConcreteCommand: a merchant books a collection. */
public class RequestPickupCommand implements PickupCommand {
    private final PickupService receiver;
    private final String owner;
    private final List<Shipment> shipments;
    private final LocalDate date;
    private final PickupSlot slot;
    private Pickup created;

    public RequestPickupCommand(PickupService receiver, String owner, List<Shipment> shipments, LocalDate date, PickupSlot slot) {
        this.receiver = receiver;
        this.owner = owner;
        this.shipments = shipments;
        this.date = date;
        this.slot = slot;
    }

    @Override
    public void execute() {
        if (created == null) {
            created = receiver.create(owner, shipments, date, slot);
        } else {
            receiver.restore(created);
        }
    }

    @Override
    public void undo() {
        receiver.remove(created);
    }

    public Pickup getCreated() {
        return created;
    }

    @Override
    public String describe() {
        return "Request pickup " + (created == null ? "" : created.getId() + " ") + "for " + shipments.size()
                + " shipment(s) on " + date + " " + slot;
    }
}
