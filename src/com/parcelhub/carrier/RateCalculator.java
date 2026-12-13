package com.parcelhub.carrier;

import com.parcelhub.quote.ShippingRequest;

/** PATTERN: Abstract Factory — AbstractProduct #2 (each courier prices parcels with its own rules). */
public interface RateCalculator {
    double calculate(CarrierService service, ShippingRequest request);

    int estimateDays(CarrierService service, ShippingRequest request);

    /** Human-readable explanation of the pricing rule (shown in the quote breakdown). */
    String describeRule(CarrierService service, ShippingRequest request);
}
