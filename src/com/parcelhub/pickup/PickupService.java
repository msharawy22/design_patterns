package com.parcelhub.pickup;

import com.parcelhub.carrier.Carrier;
import com.parcelhub.core.DataStore;
import com.parcelhub.model.User;
import com.parcelhub.shipment.Shipment;
import com.parcelhub.shipment.state.LabelCreatedState;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * PATTERN: Command — Receiver.
 * Knows how to actually create, confirm, move and cancel pickups, and enforces the
 * address, calendar and courier-capacity constraints.
 */
public class PickupService {
    private final DataStore store = DataStore.getInstance();

    /** Returns every rule the requested pickup would break (empty list = valid). */
    public List<String> validate(List<Shipment> shipments, LocalDate date, PickupSlot slot, Pickup ignore) {
        List<String> errors = new ArrayList<>();
        if (shipments.isEmpty()) {
            errors.add("Select at least one shipment.");
            return errors;
        }
        Carrier carrier = shipments.get(0).getCarrier();
        if (new java.util.HashSet<>(shipments).size() != shipments.size())
            errors.add("The same shipment is listed more than once.");
        for (Shipment s : shipments) {
            if (s.getCarrier() != carrier) errors.add("All shipments in one pickup must use the same courier.");
            if (!s.getSender().getId().equals(shipments.get(0).getSender().getId()))
                errors.add("All shipments in one pickup must leave from the same address.");
            if (ignore == null && !(s.getState() instanceof LabelCreatedState))
                errors.add(s.getId() + " is '" + s.getStateName() + "' - only labelled shipments can be collected.");
        }
        for (String e : shipments.get(0).getSender().validate()) errors.add("Pickup address: " + e);
        if (!carrier.getCatalog().serves(shipments.get(0).getSender().getCity())) {
            errors.add(carrier.getName() + " has no pickup service in " + shipments.get(0).getSender().getCity() + ".");
        }

        LocalDateTime now = store.now();
        if (date.isBefore(now.toLocalDate())) errors.add("Pickup date is in the past.");
        if (date.getDayOfWeek() == DayOfWeek.FRIDAY) errors.add("Couriers do not collect on Fridays (weekly day off).");
        if (date.equals(now.toLocalDate()) && date.atTime(slot.getStartHour(), 0).isBefore(now.plusHours(2))) {
            errors.add("Same-day pickups need at least 2 hours notice; choose a later slot.");
        }
        if (date.isAfter(now.toLocalDate().plusDays(14))) errors.add("Pickups can be booked up to 14 days ahead.");

        int parcels = 0;
        double weight = 0;
        for (Shipment s : shipments) {
            parcels += s.getContents().countParcels();
            weight += s.getContents().getWeightKg();
        }
        for (Pickup p : store.getPickups()) {
            if (p != ignore && p.isActive() && p.getCarrier() == carrier && p.getDate().equals(date) && p.getSlot() == slot) {
                parcels += p.totalParcels();
                weight += p.totalWeight();
            }
        }
        int maxParcels = carrier.getCatalog().getPickupParcelCapacityPerSlot();
        double maxWeight = carrier.getCatalog().getPickupWeightCapacityPerSlot();
        if (parcels > maxParcels) {
            errors.add(carrier.getName() + " slot capacity exceeded: " + parcels + " parcels booked, limit " + maxParcels + ".");
        }
        if (weight > maxWeight) {
            errors.add(carrier.getName() + " slot weight limit exceeded: " + Math.round(weight) + " kg, limit " + maxWeight + " kg.");
        }
        return errors;
    }

    public Pickup create(String owner, List<Shipment> shipments, LocalDate date, PickupSlot slot) {
        List<String> errors = validate(shipments, date, slot, null);
        if (!errors.isEmpty()) throw new PickupValidationException(errors);
        Pickup p = new Pickup(store.nextId("PU"), owner, shipments.get(0).getCarrier(), shipments.get(0).getSender(),
                shipments, date, slot);
        for (Shipment s : shipments) s.schedulePickup(p.getId());
        store.getPickups().add(0, p);
        return p;
    }

    public void remove(Pickup p) {
        requireStatus(p, PickupStatus.REQUESTED, "withdraw");
        for (Shipment s : p.getShipments()) s.unschedulePickup();
        store.getPickups().remove(p);
    }

    public void restore(Pickup p) {
        store.getPickups().add(0, p);
        for (Shipment s : p.getShipments()) s.schedulePickup(p.getId());
    }

    public void confirm(Pickup p, String dispatcher) {
        requireStatus(p, PickupStatus.REQUESTED, "confirm");
        p.setStatus(PickupStatus.CONFIRMED);
        p.setConfirmedBy(dispatcher);
        notifyOwner(p, "Pickup " + p.getId() + " confirmed", "Courier " + p.getCarrier().getName() + " will collect on "
                + p.getDate() + " (" + p.getSlot() + ").");
    }

    public void unconfirm(Pickup p) {
        requireStatus(p, PickupStatus.CONFIRMED, "un-confirm");
        requireAllWaitingForCollection(p, "un-confirmed");
        p.setStatus(PickupStatus.REQUESTED);
        p.setConfirmedBy(null);
    }

    public void reschedule(Pickup p, LocalDate date, PickupSlot slot, boolean validate) {
        if (!p.isActive()) throw new IllegalStateException("Only active pickups can be rescheduled.");
        if (validate) {
            List<String> errors = validate(p.getShipments(), date, slot, p);
            if (!errors.isEmpty()) throw new PickupValidationException(errors);
        }
        p.setDate(date);
        p.setSlot(slot);
        notifyOwner(p, "Pickup " + p.getId() + " rescheduled", "New time: " + date + " (" + slot + ").");
    }

    public void cancel(Pickup p) {
        if (!p.isActive()) throw new IllegalStateException("Pickup " + p.getId() + " is already " + p.getStatus() + ".");
        requireAllWaitingForCollection(p, "cancelled");
        p.setStatus(PickupStatus.CANCELLED);
        for (Shipment s : p.getShipments()) s.unschedulePickup();
        notifyOwner(p, "Pickup " + p.getId() + " cancelled", "Shipments are back to 'Label created' and can be rebooked.");
    }

    /**
     * Undo of a cancellation. Every precondition is checked BEFORE anything changes, so a failed
     * reinstate never leaves some shipments re-scheduled against a still-cancelled pickup.
     */
    public void reinstate(Pickup p, PickupStatus previous) {
        requireStatus(p, PickupStatus.CANCELLED, "reinstate");
        List<String> errors = new ArrayList<>();
        for (Shipment s : p.getShipments()) {
            if (!(s.getState() instanceof LabelCreatedState))
                errors.add(s.getId() + " is now '" + s.getStateName() + "' and can no longer join this pickup.");
        }
        errors.addAll(validate(p.getShipments(), p.getDate(), p.getSlot(), p));
        if (!errors.isEmpty()) throw new PickupValidationException(errors);
        for (Shipment s : p.getShipments()) s.schedulePickup(p.getId());
        p.setStatus(previous);
        notifyOwner(p, "Pickup " + p.getId() + " reinstated", "The cancellation was undone by dispatch.");
    }

    private void requireAllWaitingForCollection(Pickup p, String action) {
        for (Shipment s : p.getShipments()) {
            if (!s.getStateName().equals("Pickup scheduled")) {
                throw new IllegalStateException(s.getId() + " was already collected; the pickup can no longer be " + action + ".");
            }
        }
    }

    /** First date (from 'from' onwards) that is not a Friday. */
    public static LocalDate nextWorkingDay(LocalDate from) {
        LocalDate d = from;
        while (d.getDayOfWeek() == DayOfWeek.FRIDAY) d = d.plusDays(1);
        return d;
    }

    private void requireStatus(Pickup p, PickupStatus expected, String action) {
        if (p.getStatus() != expected) {
            throw new IllegalStateException("Cannot " + action + " pickup " + p.getId() + ": it is " + p.getStatus() + ".");
        }
    }

    private void notifyOwner(Pickup p, String subject, String body) {
        User owner = store.findUser(p.getOwnerUsername());
        if (owner != null) owner.notify(subject, body);
    }
}
