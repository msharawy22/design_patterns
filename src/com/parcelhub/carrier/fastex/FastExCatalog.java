package com.parcelhub.carrier.fastex;

import com.parcelhub.carrier.CarrierService;
import com.parcelhub.carrier.ServiceCatalog;
import com.parcelhub.carrier.ServiceLevel;
import com.parcelhub.model.CityDirectory;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** PATTERN: Abstract Factory — ConcreteProduct (FastEx catalog: nationwide, premium, includes same-day). */
public class FastExCatalog implements ServiceCatalog {
    private final List<CarrierService> services = Arrays.asList(
            new CarrierService("FastEx", "FX-SD", "Same Day", ServiceLevel.SAME_DAY, 85, 6.0, 0.60, 0, 10, 60, true, true),
            new CarrierService("FastEx", "FX-EX", "Express", ServiceLevel.EXPRESS, 60, 7.0, 0.12, 1, 30, 2000, true, true),
            new CarrierService("FastEx", "FX-ST", "Standard", ServiceLevel.STANDARD, 45, 5.0, 0.08, 2, 50, 2000, false, true));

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
        return 6;
    }

    @Override
    public double getPickupWeightCapacityPerSlot() {
        return 150;
    }

    @Override
    public double getLiabilityCap() {
        return 1500;
    }
}
