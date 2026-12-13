package com.parcelhub.pickup;

import java.time.LocalDate;

/** PATTERN: Command — ConcreteCommand: moves a pickup; remembers the old slot for undo. */
public class ReschedulePickupCommand implements PickupCommand {
    private final PickupService receiver;
    private final Pickup pickup;
    private final LocalDate newDate;
    private final PickupSlot newSlot;
    private LocalDate oldDate;
    private PickupSlot oldSlot;

    public ReschedulePickupCommand(PickupService receiver, Pickup pickup, LocalDate newDate, PickupSlot newSlot) {
        this.receiver = receiver;
        this.pickup = pickup;
        this.newDate = newDate;
        this.newSlot = newSlot;
    }

    @Override
    public void execute() {
        oldDate = pickup.getDate();
        oldSlot = pickup.getSlot();
        receiver.reschedule(pickup, newDate, newSlot, true);
    }

    @Override
    public void undo() {
        receiver.reschedule(pickup, oldDate, oldSlot, false);
    }

    @Override
    public String describe() {
        return "Reschedule pickup " + pickup.getId() + " from " + (oldDate == null ? pickup.getDate() : oldDate) + " "
                + (oldSlot == null ? pickup.getSlot() : oldSlot) + " to " + newDate + " " + newSlot;
    }
}
