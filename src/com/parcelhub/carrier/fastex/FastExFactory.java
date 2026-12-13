package com.parcelhub.carrier.fastex;

import com.parcelhub.carrier.CarrierFactory;
import com.parcelhub.carrier.CarrierTrackingFeed;
import com.parcelhub.carrier.RateCalculator;
import com.parcelhub.carrier.ServiceCatalog;
import com.parcelhub.label.LabelRenderer;
import com.parcelhub.label.ZplLabelRenderer;

/** PATTERN: Abstract Factory — ConcreteFactory for the FastEx courier family. */
public class FastExFactory implements CarrierFactory {
    @Override
    public String getCarrierName() {
        return "FastEx";
    }

    @Override
    public String getCarrierCode() {
        return "FX";
    }

    @Override
    public String getBrandColor() {
        return "#6A1B9A";
    }

    @Override
    public ServiceCatalog createServiceCatalog() {
        return new FastExCatalog();
    }

    @Override
    public RateCalculator createRateCalculator() {
        return new FastExRateCalculator();
    }

    @Override
    public CarrierTrackingFeed createTrackingFeed() {
        return new FastExTrackingAdapter(new FastExLegacyApi());
    }

    /** FastEx hubs print on thermal Zebra printers. */
    @Override
    public LabelRenderer createLabelRenderer() {
        return new ZplLabelRenderer();
    }
}
