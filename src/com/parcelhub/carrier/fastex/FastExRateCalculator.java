package com.parcelhub.carrier.fastex;

import com.parcelhub.carrier.CarrierService;
import com.parcelhub.carrier.RateCalculator;
import com.parcelhub.quote.ShippingRequest;

import java.util.Locale;

/**
 * PATTERN: Abstract Factory — ConcreteProduct.
 * FastEx bills the greater of actual and volumetric weight (divisor 5000) and adds a 12% fuel surcharge.
 */
public class FastExRateCalculator implements RateCalculator {
    private static final double VOLUMETRIC_DIVISOR = 5000.0;
    private static final double FUEL_SURCHARGE = 0.12;

    private double chargeableWeight(ShippingRequest r) {
        return Math.max(r.getWeightKg(), r.getVolumeCm3() / VOLUMETRIC_DIVISOR);
    }

    @Override
    public double calculate(CarrierService s, ShippingRequest r) {
        double net = s.getBaseFee() + s.getPerKg() * chargeableWeight(r) + s.getPerKm() * r.getDistanceKm();
        return net * (1 + FUEL_SURCHARGE);
    }

    @Override
    public int estimateDays(CarrierService s, ShippingRequest r) {
        return s.getBaseDays() + (s.getBaseDays() > 0 && r.getDistanceKm() > 500 ? 1 : 0);
    }

    @Override
    public String describeRule(CarrierService s, ShippingRequest r) {
        return String.format(Locale.ENGLISH, "FastEx: base %.0f + %.1f/kg x %.2f kg chargeable (vol/5000) + %.2f/km x %.0f km, +12%% fuel",
                s.getBaseFee(), s.getPerKg(), chargeableWeight(r), s.getPerKm(), r.getDistanceKm());
    }
}
