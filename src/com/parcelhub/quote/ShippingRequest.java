package com.parcelhub.quote;

import com.parcelhub.carrier.ServiceLevel;
import com.parcelhub.model.CityDirectory;
import com.parcelhub.shipment.ShipmentItem;

/** What the seller wants to ship; input to every courier's rate calculator. */
public class ShippingRequest {
    private final String originCity;
    private final String destinationCity;
    private final double distanceKm;
    private final double weightKg;
    private final double volumeCm3;
    private final double declaredValue;
    private final ServiceLevel levelFilter;
    private final OptionalServices options;

    public ShippingRequest(String originCity, String destinationCity, double weightKg, double volumeCm3,
                           double declaredValue, ServiceLevel levelFilter, OptionalServices options) {
        if (!(weightKg > 0) || Double.isInfinite(weightKg)) throw new IllegalArgumentException("Weight must be greater than zero.");
        if (!(volumeCm3 > 0) || Double.isInfinite(volumeCm3)) throw new IllegalArgumentException("Dimensions must be greater than zero.");
        this.originCity = originCity;
        this.destinationCity = destinationCity;
        this.distanceKm = CityDirectory.distanceKm(originCity, destinationCity);
        this.weightKg = weightKg;
        this.volumeCm3 = volumeCm3;
        this.declaredValue = declaredValue;
        this.levelFilter = levelFilter;
        this.options = options == null ? OptionalServices.none() : options;
    }

    /** Builds a request from a (possibly consolidated) shipment item. */
    public static ShippingRequest forItem(String origin, String destination, ShipmentItem item,
                                          ServiceLevel levelFilter, OptionalServices options) {
        return new ShippingRequest(origin, destination, item.getWeightKg(), item.getVolumeCm3(),
                item.getDeclaredValue(), levelFilter, options);
    }

    public String getOriginCity() { return originCity; }
    public String getDestinationCity() { return destinationCity; }
    public double getDistanceKm() { return distanceKm; }
    public double getWeightKg() { return weightKg; }
    public double getVolumeCm3() { return volumeCm3; }
    public double getDeclaredValue() { return declaredValue; }
    public ServiceLevel getLevelFilter() { return levelFilter; }
    public OptionalServices getOptions() { return options; }
}
