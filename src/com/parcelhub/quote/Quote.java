package com.parcelhub.quote;

import com.parcelhub.carrier.Carrier;
import com.parcelhub.carrier.CarrierService;

import java.util.List;

/** PATTERN: Decorator — Component interface (a priced courier offer). */
public interface Quote {
    Carrier getCarrier();

    CarrierService getService();

    /** Total price including every optional service wrapped around the base quote. */
    double getCost();

    /** Price of the courier service alone, before options. */
    double getBaseCost();

    int getEstimatedDays();

    String getDescription();

    /** One line per price component, from the base rule to the outermost decorator. */
    List<String> getBreakdown();

    /** Value covered by insurance (0 when the quote is not insured). */
    double getInsuredValue();
}
