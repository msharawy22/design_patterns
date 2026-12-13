package com.parcelhub.carrier.ecoship;

import com.parcelhub.carrier.CarrierService;
import com.parcelhub.carrier.RateCalculator;
import com.parcelhub.quote.ShippingRequest;

import java.util.Locale;

/**
 * PATTERN: Abstract Factory — ConcreteProduct.
 * EcoShip: volumetric divisor 6000, 20% rail discount on distance, fixed 3 EGP carbon-offset fee.
 */
public class EcoShipRateCalculator implements RateCalculator {
    private static final double CARBON_FEE = 3.0;

    private double chargeableWeight(ShippingRequest r) {
        return Math.max(r.getWeightKg(), r.getVolumeCm3() / 6000.0);
    }

    @Override
    public double calculate(CarrierService s, ShippingRequest r) {
        return s.getBaseFee() + s.getPerKg() * chargeableWeight(r) + s.getPerKm() * r.getDistanceKm() * 0.8 + CARBON_FEE;
    }

    @Override
    public int estimateDays(CarrierService s, ShippingRequest r) {
        return s.getBaseDays() + (r.getDistanceKm() > 200 ? 1 : 0);
    }

    @Override
    public String describeRule(CarrierService s, ShippingRequest r) {
        return String.format(Locale.ENGLISH, "EcoShip: base %.0f + %.1f/kg x %.2f kg (vol/6000) + %.2f/km x %.0f km x 0.8 + 3 carbon fee",
                s.getBaseFee(), s.getPerKg(), chargeableWeight(r), s.getPerKm(), r.getDistanceKm());
    }
}
