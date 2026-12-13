package com.parcelhub.carrier;

import com.parcelhub.label.LabelRenderer;

/**
 * PATTERN: Abstract Factory (Creational) — AbstractFactory.
 * <p>
 * Each courier needs a FAMILY of objects that must match each other: its service
 * catalog, its pricing rules, its tracking-API adapter and its label printer format.
 * Mixing a FastEx catalog with SwiftPost pricing would produce wrong quotes, so one
 * concrete factory per courier creates the whole consistent family. Adding a fourth
 * courier means adding one new factory — no screen or service has to change.
 */
public interface CarrierFactory {
    String getCarrierName();

    String getCarrierCode();

    /** Brand colour used by the GUI and labels (hex, e.g. "#7B2CBF"). */
    String getBrandColor();

    ServiceCatalog createServiceCatalog();

    RateCalculator createRateCalculator();

    CarrierTrackingFeed createTrackingFeed();

    LabelRenderer createLabelRenderer();
}
