package com.parcelhub.carrier.ecoship;

import com.parcelhub.carrier.CarrierFactory;
import com.parcelhub.carrier.CarrierTrackingFeed;
import com.parcelhub.carrier.RateCalculator;
import com.parcelhub.carrier.ServiceCatalog;
import com.parcelhub.label.LabelRenderer;
import com.parcelhub.label.PlainTextLabelRenderer;

/** PATTERN: Abstract Factory — ConcreteFactory for the EcoShip courier family. */
public class EcoShipFactory implements CarrierFactory {
    @Override
    public String getCarrierName() {
        return "EcoShip";
    }

    @Override
    public String getCarrierCode() {
        return "EC";
    }

    @Override
    public String getBrandColor() {
        return "#2E7D32";
    }

    @Override
    public ServiceCatalog createServiceCatalog() {
        return new EcoShipCatalog();
    }

    @Override
    public RateCalculator createRateCalculator() {
        return new EcoShipRateCalculator();
    }

    @Override
    public CarrierTrackingFeed createTrackingFeed() {
        return new EcoShipTrackingAdapter(new EcoShipRestClient());
    }

    /** EcoShip couriers print plain-text slips on recycled paper. */
    @Override
    public LabelRenderer createLabelRenderer() {
        return new PlainTextLabelRenderer();
    }
}
