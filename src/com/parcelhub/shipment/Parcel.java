package com.parcelhub.shipment;

import com.parcelhub.core.DataStore;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** PATTERN: Composite — Leaf (one physical box with contents and dimensions). */
public class Parcel implements ShipmentItem {
    private final String id;
    private final String contents;
    private final ParcelCategory category;
    private final double lengthCm;
    private final double widthCm;
    private final double heightCm;
    private final double weightKg;
    private final double declaredValue;

    public Parcel(String contents, ParcelCategory category, double lengthCm, double widthCm, double heightCm,
                  double weightKg, double declaredValue) {
        this(DataStore.getInstance().nextId("PCL"), contents, category, lengthCm, widthCm, heightCm, weightKg, declaredValue);
    }

    private Parcel(String id, String contents, ParcelCategory category, double lengthCm, double widthCm, double heightCm,
                   double weightKg, double declaredValue) {
        if (contents == null || contents.trim().isEmpty()) throw new IllegalArgumentException("Parcel contents are required.");
        if (!positive(lengthCm) || !positive(widthCm) || !positive(heightCm)) throw new IllegalArgumentException("Dimensions must be positive.");
        if (!positive(weightKg)) throw new IllegalArgumentException("Weight must be positive.");
        if (!(declaredValue >= 0) || Double.isInfinite(declaredValue)) throw new IllegalArgumentException("Declared value cannot be negative.");
        this.id = id;
        this.contents = contents.trim();
        this.category = category;
        this.lengthCm = lengthCm;
        this.widthCm = widthCm;
        this.heightCm = heightCm;
        this.weightKg = weightKg;
        this.declaredValue = declaredValue;
    }

    @Override
    public ShipmentItem copy() {
        return new Parcel(contents, category, lengthCm, widthCm, heightCm, weightKg, declaredValue);
    }

    @Override
    public String getName() {
        return contents;
    }

    @Override
    public double getWeightKg() {
        return weightKg;
    }

    @Override
    public double getVolumeCm3() {
        return lengthCm * widthCm * heightCm;
    }

    @Override
    public double getDeclaredValue() {
        return declaredValue;
    }

    @Override
    public int countParcels() {
        return 1;
    }

    @Override
    public List<Parcel> getParcels() {
        return Collections.singletonList(this);
    }

    @Override
    public List<ShipmentItem> getChildren() {
        return Collections.emptyList();
    }

    @Override
    public boolean isComposite() {
        return false;
    }

    public String getId() { return id; }
    public ParcelCategory getCategory() { return category; }
    public double getLengthCm() { return lengthCm; }
    public double getWidthCm() { return widthCm; }
    public double getHeightCm() { return heightCm; }

    public String dimensions() {
        return String.format(Locale.ENGLISH, "%.0fx%.0fx%.0f cm", lengthCm, widthCm, heightCm);
    }

    @Override
    public String toString() {
        return String.format(Locale.ENGLISH, "%s [%s] %s, %.2f kg", contents, category, dimensions(), weightKg);
    }

    /** NaN-safe check: NaN and infinity are rejected (plain "x <= 0" lets NaN through). */
    private static boolean positive(double v) {
        return v > 0 && !Double.isInfinite(v);
    }
}
