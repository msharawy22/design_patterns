package com.parcelhub.shipment;

import java.util.List;

/**
 * PATTERN: Composite (Structural) — Component.
 * PATTERN: Prototype — every item can deep-copy itself.
 * <p>
 * A shipment may contain one parcel or a consolidated bundle of parcels, and bundles may
 * contain other bundles (e.g. "Order #55" = "Box A" + "Accessories bag"). Pricing, labels,
 * pickup capacity and claims all ask the same questions (weight? volume? value? how many
 * parcels?) and must not care whether they are talking to a single parcel or a group.
 */
public interface ShipmentItem extends Prototype<ShipmentItem> {
    String getName();

    double getWeightKg();

    double getVolumeCm3();

    double getDeclaredValue();

    int countParcels();

    /** All leaf parcels inside this item (the item itself for a leaf). */
    List<Parcel> getParcels();

    /** Direct children (empty for a leaf). */
    List<ShipmentItem> getChildren();

    boolean isComposite();
}
