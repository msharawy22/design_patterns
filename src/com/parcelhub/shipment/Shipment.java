package com.parcelhub.shipment;

import com.parcelhub.carrier.Carrier;
import com.parcelhub.carrier.SimulationProfile;
import com.parcelhub.core.DataStore;
import com.parcelhub.core.Fmt;
import com.parcelhub.model.Address;
import com.parcelhub.quote.Quote;
import com.parcelhub.shipment.observer.ShipmentObserver;
import com.parcelhub.shipment.observer.ShipmentUpdate;
import com.parcelhub.shipment.state.CreatedState;
import com.parcelhub.shipment.state.ShipmentState;
import com.parcelhub.tracking.TrackingEvent;
import com.parcelhub.tracking.TrackingEventType;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The central domain object. It plays three pattern roles:
 * <ul>
 *   <li>PATTERN: State — Context: its behaviour depends on the current {@link ShipmentState}.</li>
 *   <li>PATTERN: Observer — Subject: interested parties are notified on every status change or scan.</li>
 *   <li>PATTERN: Prototype — ConcretePrototype: {@link #copy()} is used for "repeat shipment",
 *       saved templates and for generating return shipments.</li>
 * </ul>
 * Instances are created through {@link ShipmentBuilder} (PATTERN: Builder — Product).
 */
public class Shipment implements Prototype<Shipment> {
    private final String id;
    private final String trackingNumber;
    private final String ownerUsername;
    private final Address sender;
    private final Address recipient;
    private final ShipmentItem contents;
    private Quote quote;
    private final String reference;
    private final String instructions;
    private final LocalDateTime createdAt;
    private final boolean returnShipment;
    private final String originalShipmentId;
    private SimulationProfile simulationProfile;

    private ShipmentState state = new CreatedState();
    private LocalDateTime labelCreatedAt;
    private LocalDateTime promisedBy;
    private LocalDateTime deliveredAt;
    private String pickupId;
    private int importedCarrierEvents;
    private final List<TrackingEvent> events = new ArrayList<>();
    private final List<String> statusHistory = new ArrayList<>();
    private final transient List<ShipmentObserver> observers = new ArrayList<>();

    /** Only the builder (and copy) create shipments. */
    Shipment(ShipmentBuilder b, ShipmentItem contents) {
        DataStore store = DataStore.getInstance();
        this.id = store.nextId("SHP");
        this.trackingNumber = newTrackingNumber(b.getQuote().getCarrier());
        this.ownerUsername = b.getOwnerUsername();
        this.sender = b.getSender().copy();
        this.recipient = b.getRecipient().copy();
        this.contents = contents;
        this.quote = b.getQuote();
        this.reference = b.getReference();
        this.instructions = b.getInstructions();
        this.simulationProfile = b.getSimulationProfile();
        this.returnShipment = b.isReturnShipment();
        this.originalShipmentId = b.getOriginalShipmentId();
        this.createdAt = store.now();
        statusHistory.add(Fmt.dateTime(createdAt) + "  Created");
    }

    private Shipment(Shipment source, Address newSender, Address newRecipient, boolean isReturn, String originalId) {
        DataStore store = DataStore.getInstance();
        this.id = store.nextId("SHP");
        this.trackingNumber = newTrackingNumber(source.quote.getCarrier());
        this.ownerUsername = source.ownerUsername;
        this.sender = newSender.copy();
        this.recipient = newRecipient.copy();
        this.contents = source.contents.copy();
        this.quote = source.quote;
        this.reference = source.reference;
        this.instructions = isReturn ? "Return to merchant" : source.instructions;
        this.simulationProfile = null;
        this.returnShipment = isReturn;
        this.originalShipmentId = originalId;
        this.createdAt = store.now();
        statusHistory.add(Fmt.dateTime(createdAt) + "  Created (copied from " + source.id + ")");
    }

    private static String newTrackingNumber(Carrier carrier) {
        String seq = DataStore.getInstance().nextId("TRK").substring(4);
        long n = (Long.parseLong(seq) * 7919L + 104729L) % 1_000_000_000L;
        return carrier.getCode() + String.format("%09d", n) + "EG";
    }

    /** PATTERN: Prototype — deep copy with a new identity, fresh lifecycle and no observers. */
    @Override
    public Shipment copy() {
        return new Shipment(this, sender, recipient, false, null);
    }

    /** Prototype variant used by returns: same contents and courier, addresses swapped. */
    public Shipment copyAsReturn() {
        return new Shipment(this, recipient, sender, true, id);
    }

    // ------------------------------------------------------------------ State pattern delegation
    public void generateLabel() {
        state.generateLabel(this);
    }

    public void schedulePickup(String pickupId) {
        state.schedulePickup(this, pickupId);
    }

    public void unschedulePickup() {
        state.unschedulePickup(this);
    }

    public void cancel(String reason) {
        state.cancel(this, reason);
    }

    public void applyTrackingEvent(TrackingEvent event) {
        state.onTrackingEvent(this, event);
    }

    public void markReturned() {
        state.markReturned(this);
    }

    /** Called only by state objects to move to the next state. */
    public void transitionTo(ShipmentState next, String reason, TrackingEvent cause) {
        ShipmentState previous = this.state;
        this.state = next;
        statusHistory.add(Fmt.dateTime(cause != null ? cause.getTime() : DataStore.getInstance().now())
                + "  " + previous.getName() + " -> " + next.getName() + (reason == null ? "" : " (" + reason + ")"));
        notifyObservers(new ShipmentUpdate(this, previous.getName(), next.getName(), cause, reason));
    }

    /** Called by state objects to store a scan; also tracks the delivery time. */
    public void recordEvent(TrackingEvent e) {
        events.add(e);
        if (e.getType() == TrackingEventType.DELIVERED) {
            deliveredAt = e.getTime();
        }
    }

    /** Scan recorded without a status change (e.g. "arrived at hub" while in transit). */
    public void notifyScanOnly(TrackingEvent e) {
        notifyObservers(new ShipmentUpdate(this, state.getName(), state.getName(), e, null));
    }

    public void markLabelCreated(LocalDateTime when) {
        this.labelCreatedAt = when;
        int days = quote.getEstimatedDays();
        this.promisedBy = days <= 0 ? when.plusHours(12) : when.toLocalDate().plusDays(days).atTime(23, 59);
    }

    public void setPickupId(String pickupId) {
        this.pickupId = pickupId;
    }

    // ------------------------------------------------------------------ Observer pattern (Subject)
    public void attach(ShipmentObserver o) {
        if (!observers.contains(o)) observers.add(o);
    }

    public void detach(ShipmentObserver o) {
        observers.remove(o);
    }

    public List<ShipmentObserver> getObservers() {
        return Collections.unmodifiableList(observers);
    }

    private void notifyObservers(ShipmentUpdate update) {
        for (ShipmentObserver o : new ArrayList<>(observers)) {
            o.update(update);
        }
    }

    // ------------------------------------------------------------------ queries
    public boolean isLate() {
        if (promisedBy == null) return false;
        if (deliveredAt != null) return deliveredAt.isAfter(promisedBy);
        return !state.isTerminal() && DataStore.getInstance().now().isAfter(promisedBy);
    }

    public boolean isDelivered() {
        return deliveredAt != null;
    }

    public double getTransitDays() {
        if (deliveredAt == null || labelCreatedAt == null) return -1;
        return java.time.Duration.between(labelCreatedAt, deliveredAt).toHours() / 24.0;
    }

    public TrackingEvent getLastEvent() {
        return events.isEmpty() ? null : events.get(events.size() - 1);
    }

    public Carrier getCarrier() {
        return quote.getCarrier();
    }

    public double getShippingCost() {
        return quote.getCost();
    }

    public String getId() { return id; }
    public String getTrackingNumber() { return trackingNumber; }
    public String getOwnerUsername() { return ownerUsername; }
    public Address getSender() { return sender; }
    public Address getRecipient() { return recipient; }
    public ShipmentItem getContents() { return contents; }
    public Quote getQuote() { return quote; }
    public void setQuote(Quote quote) { this.quote = quote; }
    public String getReference() { return reference; }
    public String getInstructions() { return instructions; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getLabelCreatedAt() { return labelCreatedAt; }
    public LocalDateTime getPromisedBy() { return promisedBy; }
    public LocalDateTime getDeliveredAt() { return deliveredAt; }
    public ShipmentState getState() { return state; }
    public String getStateName() { return state.getName(); }
    public String getPickupId() { return pickupId; }
    public List<TrackingEvent> getEvents() { return Collections.unmodifiableList(events); }
    public List<String> getStatusHistory() { return Collections.unmodifiableList(statusHistory); }
    public int getImportedCarrierEvents() { return importedCarrierEvents; }
    public void setImportedCarrierEvents(int n) { this.importedCarrierEvents = n; }
    public boolean isReturnShipment() { return returnShipment; }
    public String getOriginalShipmentId() { return originalShipmentId; }

    public SimulationProfile getSimulationProfile() {
        return simulationProfile != null ? simulationProfile : SimulationProfile.fromTrackingNumber(trackingNumber);
    }

    public void setSimulationProfile(SimulationProfile p) {
        this.simulationProfile = p;
    }

    @Override
    public String toString() {
        return id + " " + trackingNumber + " (" + getStateName() + ")";
    }
}
