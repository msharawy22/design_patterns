package com.parcelhub.pickup;

/** PATTERN: Command — ConcreteCommand: dispatch confirms the courier booking. */
public class ConfirmPickupCommand implements PickupCommand {
    private final PickupService receiver;
    private final Pickup pickup;
    private final String dispatcher;

    public ConfirmPickupCommand(PickupService receiver, Pickup pickup, String dispatcher) {
        this.receiver = receiver;
        this.pickup = pickup;
        this.dispatcher = dispatcher;
    }

    @Override
    public void execute() {
        receiver.confirm(pickup, dispatcher);
    }

    @Override
    public void undo() {
        receiver.unconfirm(pickup);
    }

    @Override
    public String describe() {
        return "Confirm pickup " + pickup.getId() + " (" + pickup.getCarrier().getName() + ", " + pickup.getDate() + " " + pickup.getSlot() + ")";
    }
}
