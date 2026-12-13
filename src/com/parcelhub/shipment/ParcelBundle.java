package com.parcelhub.shipment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * PATTERN: Composite — Composite (a consolidated group of parcels or other bundles).
 * Each bundle adds 0.15 kg of strapping/over-wrap to the weight of its children.
 */
public class ParcelBundle implements ShipmentItem {
    public static final double PACKAGING_KG = 0.15;

    private final String name;
    private final List<ShipmentItem> children = new ArrayList<>();

    public ParcelBundle(String name) {
        this.name = name;
    }

    public ParcelBundle add(ShipmentItem item) {
        if (item == null) throw new IllegalArgumentException("Cannot add an empty item to a bundle.");
        if (item == this || (item instanceof ParcelBundle && ((ParcelBundle) item).containsItem(this)))
            throw new IllegalArgumentException("A bundle cannot contain itself (directly or through a nested bundle).");
        if (children.contains(item)) throw new IllegalArgumentException("This item is already in the bundle.");
        children.add(item);
        return this;
    }

    /** True if 'target' is this bundle or appears anywhere below it. */
    private boolean containsItem(ShipmentItem target) {
        if (target == this) return true;
        for (ShipmentItem c : children) {
            if (c == target || (c instanceof ParcelBundle && ((ParcelBundle) c).containsItem(target))) return true;
        }
        return false;
    }

    public void remove(ShipmentItem item) {
        children.remove(item);
    }

    @Override
    public ShipmentItem copy() {
        ParcelBundle clone = new ParcelBundle(name);
        for (ShipmentItem child : children) {
            clone.add(child.copy());
        }
        return clone;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public double getWeightKg() {
        double total = PACKAGING_KG;
        for (ShipmentItem c : children) total += c.getWeightKg();
        return total;
    }

    @Override
    public double getVolumeCm3() {
        double total = 0;
        for (ShipmentItem c : children) total += c.getVolumeCm3();
        return total;
    }

    @Override
    public double getDeclaredValue() {
        double total = 0;
        for (ShipmentItem c : children) total += c.getDeclaredValue();
        return total;
    }

    @Override
    public int countParcels() {
        int n = 0;
        for (ShipmentItem c : children) n += c.countParcels();
        return n;
    }

    @Override
    public List<Parcel> getParcels() {
        List<Parcel> all = new ArrayList<>();
        for (ShipmentItem c : children) all.addAll(c.getParcels());
        return all;
    }

    @Override
    public List<ShipmentItem> getChildren() {
        return Collections.unmodifiableList(children);
    }

    @Override
    public boolean isComposite() {
        return true;
    }

    @Override
    public String toString() {
        return String.format(Locale.ENGLISH, "%s (%d parcels, %.2f kg)", name, countParcels(), getWeightKg());
    }
}
