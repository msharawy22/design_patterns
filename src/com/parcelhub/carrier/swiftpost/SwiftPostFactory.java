package com.parcelhub.carrier.swiftpost;

import com.parcelhub.carrier.CarrierFactory;
import com.parcelhub.carrier.CarrierTrackingFeed;
import com.parcelhub.carrier.RateCalculator;
import com.parcelhub.carrier.ServiceCatalog;
import com.parcelhub.label.HtmlLabelRenderer;
import com.parcelhub.label.LabelRenderer;

/** PATTERN: Abstract Factory — ConcreteFactory for the SwiftPost courier family. */
public class SwiftPostFactory implements CarrierFactory {
    @Override
    public String getCarrierName() {
        return "SwiftPost";
    }

    @Override
    public String getCarrierCode() {
        return "SP";
    }

    @Override
    public String getBrandColor() {
        return "#C62828";
    }

    @Override
    public ServiceCatalog createServiceCatalog() {
        return new SwiftPostCatalog();
    }

    @Override
    public RateCalculator createRateCalculator() {
        return new SwiftPostRateCalculator();
    }

    @Override
    public CarrierTrackingFeed createTrackingFeed() {
        return new SwiftPostTrackingAdapter(new SwiftPostXmlService());
    }

    /** SwiftPost branches print A6 labels from a browser. */
    @Override
    public LabelRenderer createLabelRenderer() {
        return new HtmlLabelRenderer();
    }
}
