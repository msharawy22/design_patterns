package com.parcelhub.pickup;

import com.parcelhub.carrier.Carrier;
import com.parcelhub.model.Address;
import com.parcelhub.shipment.Shipment;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A courier collection appointment for one or more labelled shipments. */
public class Pickup {
    private final String id;
    private final String ownerUsername;
    private final Carrier carrier;
    private final Address address;
    private final List<Shipment> shipments;
    private LocalDate date;
    private PickupSlot slot;
    private PickupStatus status = PickupStatus.REQUESTED;
    private String confirmedBy;

    public Pickup(String id, String ownerUsername, Carrier carrier, Address address, List<Shipment> shipments,
                  LocalDate date, PickupSlot slot) {
        this.id = id;
        this.ownerUsername = ownerUsername;
        this.carrier = carrier;
        this.address = address;
        this.shipments = new ArrayList<>(shipments);
        this.date = date;
        this.slot = slot;
    }

    public int totalParcels() {
        int n = 0;
        for (Shipment s : shipments) n += s.getContents().countParcels();
        return n;
    }

    public double totalWeight() {
        double w = 0;
        for (Shipment s : shipments) w += s.getContents().getWeightKg();
        return w;
    }

    public boolean isActive() {
        return status == PickupStatus.REQUESTED || status == PickupStatus.CONFIRMED;
    }

    public String getId() { return id; }
    public String getOwnerUsername() { return ownerUsername; }
    public Carrier getCarrier() { return carrier; }
    public Address getAddress() { return address; }
    public List<Shipment> getShipments() { return Collections.unmodifiableList(shipments); }
    public LocalDate getDate() { return date; }
    public PickupSlot getSlot() { return slot; }
    public PickupStatus getStatus() { return status; }
    public String getConfirmedBy() { return confirmedBy; }

    void setDate(LocalDate date) { this.date = date; }
    void setSlot(PickupSlot slot) { this.slot = slot; }
    void setStatus(PickupStatus status) { this.status = status; }
    void setConfirmedBy(String confirmedBy) { this.confirmedBy = confirmedBy; }

    /** Used by tracking sync once the courier scans every parcel as collected. */
    public void markCompleted() {
        this.status = PickupStatus.COMPLETED;
    }

    @Override
    public String toString() {
        return id + " " + carrier.getName() + " " + date + " " + slot;
    }
}
