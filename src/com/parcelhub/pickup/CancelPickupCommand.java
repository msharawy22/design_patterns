package com.parcelhub.pickup;

/** PATTERN: Command — ConcreteCommand: cancels a pickup; undo reinstates it and its shipments. */
public class CancelPickupCommand implements PickupCommand {
    private final PickupService receiver;
    private final Pickup pickup;
    private PickupStatus previousStatus;

    public CancelPickupCommand(PickupService receiver, Pickup pickup) {
        this.receiver = receiver;
        this.pickup = pickup;
    }

    @Override
    public void execute() {
        previousStatus = pickup.getStatus();
        receiver.cancel(pickup);
    }

    @Override
    public void undo() {
        receiver.reinstate(pickup, previousStatus);
    }

    @Override
    public String describe() {
        return "Cancel pickup " + pickup.getId() + " (" + pickup.getShipments().size() + " shipment(s))";
    }
}
