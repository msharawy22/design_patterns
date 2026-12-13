package com.parcelhub.carrier.ecoship;

import com.parcelhub.carrier.CarrierService;
import com.parcelhub.carrier.ServiceCatalog;
import com.parcelhub.carrier.ServiceLevel;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** PATTERN: Abstract Factory — ConcreteProduct (EcoShip: Delta & Canal cities only). */
public class EcoShipCatalog implements ServiceCatalog {
    private final List<CarrierService> services = Arrays.asList(
            new CarrierService("EcoShip", "EC-GX", "Green Express", ServiceLevel.EXPRESS, 55, 6.0, 0.10, 1, 20, 400, true, true),
            new CarrierService("EcoShip", "EC-ST", "Green Standard", ServiceLevel.STANDARD, 30, 4.0, 0.05, 2, 40, 400, false, true),
            new CarrierService("EcoShip", "EC-EC", "Bike & Rail Saver", ServiceLevel.ECONOMY, 20, 3.0, 0.04, 4, 60, 400, false, false));

    private final Set<String> cities = new HashSet<>(Arrays.asList(
            "Cairo", "Giza", "Alexandria", "Mansoura", "Tanta", "Zagazig", "Ismailia", "Port Said", "Suez"));

    @Override
    public List<CarrierService> getServices() {
        return services;
    }

    @Override
    public Set<String> getServiceCities() {
        return cities;
    }

    @Override
    public int getPickupParcelCapacityPerSlot() {
        return 8;
    }

    @Override
    public double getPickupWeightCapacityPerSlot() {
        return 200;
    }

    @Override
    public double getLiabilityCap() {
        return 1000;
    }
}
