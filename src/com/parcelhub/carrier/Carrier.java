package com.parcelhub.carrier;

import com.parcelhub.label.LabelRenderer;

/**
 * PATTERN: Abstract Factory — Client.
 * A courier as the platform sees it. It asks its factory for one consistent family of
 * products once, and the rest of the system works only with the abstract product types.
 */
public class Carrier {
    private final CarrierFactory factory;
    private final ServiceCatalog catalog;
    private final RateCalculator rateCalculator;
    private final CarrierTrackingFeed trackingFeed;

    public Carrier(CarrierFactory factory) {
        this.factory = factory;
        this.catalog = factory.createServiceCatalog();
        this.rateCalculator = factory.createRateCalculator();
        this.trackingFeed = factory.createTrackingFeed();
    }

    public String getName() {
        return factory.getCarrierName();
    }

    public String getCode() {
        return factory.getCarrierCode();
    }

    public String getBrandColor() {
        return factory.getBrandColor();
    }

    public ServiceCatalog getCatalog() {
        return catalog;
    }

    public RateCalculator getRateCalculator() {
        return rateCalculator;
    }

    public CarrierTrackingFeed getTrackingFeed() {
        return trackingFeed;
    }

    /** A fresh renderer each time, because renderers keep per-label output state. */
    public LabelRenderer createDefaultLabelRenderer() {
        return factory.createLabelRenderer();
    }

    public CarrierService findService(String code) {
        for (CarrierService s : catalog.getServices()) {
            if (s.getCode().equals(code)) {
                return s;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return getName();
    }
}
