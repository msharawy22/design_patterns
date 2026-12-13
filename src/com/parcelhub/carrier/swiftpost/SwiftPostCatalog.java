package com.parcelhub.carrier.swiftpost;

import com.parcelhub.carrier.CarrierService;
import com.parcelhub.carrier.ServiceCatalog;
import com.parcelhub.carrier.ServiceLevel;
import com.parcelhub.model.CityDirectory;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** PATTERN: Abstract Factory — ConcreteProduct (SwiftPost: cheap, nationwide, heavy parcels, no same-day). */
public class SwiftPostCatalog implements ServiceCatalog {
    private final List<CarrierService> services = Arrays.asList(
            new CarrierService("SwiftPost", "SP-EX", "Priority", ServiceLevel.EXPRESS, 40, 5.0, 0, 2, 30, 2000, false, true),
            new CarrierService("SwiftPost", "SP-ST", "Parcel Post", ServiceLevel.STANDARD, 25, 3.5, 0, 3, 70, 2000, false, true),
            new CarrierService("SwiftPost", "SP-EC", "Saver", ServiceLevel.ECONOMY, 18, 2.5, 0, 5, 100, 2000, false, false));

    @Override
    public List<CarrierService> getServices() {
        return services;
    }

    @Override
    public Set<String> getServiceCities() {
        return new HashSet<>(CityDirectory.cities());
    }

    @Override
    public int getPickupParcelCapacityPerSlot() {
        return 12;
    }

    @Override
    public double getPickupWeightCapacityPerSlot() {
        return 400;
    }

    @Override
    public double getLiabilityCap() {
        return 800;
    }
}
