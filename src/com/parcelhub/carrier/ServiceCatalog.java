package com.parcelhub.carrier;

import java.util.List;
import java.util.Set;

/** PATTERN: Abstract Factory — AbstractProduct #1 (a courier's services and operating limits). */
public interface ServiceCatalog {
    List<CarrierService> getServices();

    Set<String> getServiceCities();

    /** Maximum number of parcels the courier can collect in one pickup slot. */
    int getPickupParcelCapacityPerSlot();

    /** Maximum total weight (kg) the courier can collect in one pickup slot. */
    double getPickupWeightCapacityPerSlot();

    /** Courier liability for uninsured parcels (EGP). */
    double getLiabilityCap();

    default boolean serves(String city) {
        return getServiceCities().contains(city);
    }
}
