package com.parcelhub.carrier.swiftpost;

import com.parcelhub.carrier.CarrierService;
import com.parcelhub.carrier.RateCalculator;
import com.parcelhub.quote.ShippingRequest;

import java.util.Locale;

/**
 * PATTERN: Abstract Factory — ConcreteProduct.
 * SwiftPost uses distance ZONES (not per-km pricing) and bills actual weight only.
 */
public class SwiftPostRateCalculator implements RateCalculator {

    int zone(double km) {
        if (km < 50) return 1;
        if (km < 250) return 2;
        if (km < 600) return 3;
        return 4;
    }

    private double zoneMultiplier(int zone) {
        switch (zone) {
            case 1: return 1.0;
            case 2: return 1.3;
            case 3: return 1.7;
            default: return 2.2;
        }
    }

    @Override
    public double calculate(CarrierService s, ShippingRequest r) {
        return s.getBaseFee() * zoneMultiplier(zone(r.getDistanceKm())) + s.getPerKg() * r.getWeightKg();
    }

    @Override
    public int estimateDays(CarrierService s, ShippingRequest r) {
        return s.getBaseDays() + (zone(r.getDistanceKm()) >= 3 ? 1 : 0);
    }

    @Override
    public String describeRule(CarrierService s, ShippingRequest r) {
        int z = zone(r.getDistanceKm());
        return String.format(Locale.ENGLISH, "SwiftPost: zone %d base %.0f x %.1f + %.1f/kg x %.2f kg actual weight",
                z, s.getBaseFee(), zoneMultiplier(z), s.getPerKg(), r.getWeightKg());
    }
}
