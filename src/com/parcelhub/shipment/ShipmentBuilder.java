package com.parcelhub.shipment;

import com.parcelhub.carrier.SimulationProfile;
import com.parcelhub.model.Address;
import com.parcelhub.quote.Quote;

import java.util.ArrayList;
import java.util.List;

/**
 * PATTERN: Builder (Creational) — Builder.
 * <p>
 * A shipment needs several mandatory parts (sender, recipient, at least one parcel, a reserved
 * courier quote) and many optional ones (reference, instructions, consolidation of several
 * parcels into one bundle, demo simulation profile). A telescoping constructor would be
 * unreadable, and a half-built shipment must never exist. The GUI fills the builder step by
 * step; {@link #build()} validates everything and only then creates the immutable parts.
 */
public class ShipmentBuilder {
    private final String ownerUsername;
    private Address sender;
    private Address recipient;
    private final List<ShipmentItem> items = new ArrayList<>();
    private String consolidationName = "Consolidated shipment";
    private Quote quote;
    private String reference = "";
    private String instructions = "";
    private SimulationProfile simulationProfile;
    private boolean returnShipment;
    private String originalShipmentId;

    public ShipmentBuilder(String ownerUsername) {
        this.ownerUsername = ownerUsername;
    }

    public ShipmentBuilder from(Address sender) {
        this.sender = sender;
        return this;
    }

    public ShipmentBuilder to(Address recipient) {
        this.recipient = recipient;
        return this;
    }

    public ShipmentBuilder addItem(ShipmentItem item) {
        this.items.add(item);
        return this;
    }

    public ShipmentBuilder consolidateAs(String bundleName) {
        this.consolidationName = bundleName;
        return this;
    }

    public ShipmentBuilder withQuote(Quote quote) {
        this.quote = quote;
        return this;
    }

    public ShipmentBuilder reference(String reference) {
        this.reference = reference == null ? "" : reference.trim();
        return this;
    }

    public ShipmentBuilder instructions(String instructions) {
        this.instructions = instructions == null ? "" : instructions.trim();
        return this;
    }

    public ShipmentBuilder simulationProfile(SimulationProfile profile) {
        this.simulationProfile = profile;
        return this;
    }

    /** The parcels as one item: a single parcel stays a leaf; several become a bundle (Composite). */
    public ShipmentItem buildContents() {
        if (items.size() == 1) return items.get(0);
        ParcelBundle bundle = new ParcelBundle(consolidationName);
        for (ShipmentItem i : items) bundle.add(i);
        return bundle;
    }

    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        if (sender == null) errors.add("Choose a sender address.");
        else for (String e : sender.validate()) errors.add("Sender: " + e);
        if (recipient == null) errors.add("Choose a recipient address.");
        else for (String e : recipient.validate()) errors.add("Recipient: " + e);
        if (sender != null && recipient != null && sender.getId() != null && sender.getId().equals(recipient.getId())) {
            errors.add("Sender and recipient must be different addresses.");
        }
        if (items.isEmpty()) errors.add("Add at least one parcel.");
        String refError = com.parcelhub.core.TextRules.checkReference(reference);
        if (refError != null) errors.add(refError);
        String notesError = com.parcelhub.core.TextRules.checkNotes(instructions);
        if (notesError != null) errors.add(notesError);
        if (quote == null) {
            errors.add("Select a courier quote to reserve a service.");
        } else if (!items.isEmpty() && sender != null && recipient != null) {
            ShipmentItem contents = buildContents();
            if (contents.getWeightKg() > quote.getService().getMaxWeightKg()) {
                errors.add("Total weight exceeds " + quote.getService() + " limit of " + quote.getService().getMaxWeightKg() + " kg.");
            }
            if (!quote.getCarrier().getCatalog().serves(sender.getCity()) || !quote.getCarrier().getCatalog().serves(recipient.getCity())) {
                errors.add(quote.getCarrier().getName() + " does not serve this route.");
            }
        }
        return errors;
    }

    public Shipment build() {
        List<String> errors = validate();
        if (!errors.isEmpty()) {
            throw new IllegalStateException(String.join("\n", errors));
        }
        return new Shipment(this, buildContents());
    }

    public List<ShipmentItem> getItems() { return items; }
    public String getOwnerUsername() { return ownerUsername; }
    public Address getSender() { return sender; }
    public Address getRecipient() { return recipient; }
    Quote getQuote() { return quote; }
    String getReference() { return reference; }
    String getInstructions() { return instructions; }
    SimulationProfile getSimulationProfile() { return simulationProfile; }
    boolean isReturnShipment() { return returnShipment; }
    String getOriginalShipmentId() { return originalShipmentId; }
}
