package com.parcelhub.quote;

import com.parcelhub.carrier.Carrier;
import com.parcelhub.carrier.CarrierService;

import java.util.List;

/**
 * PATTERN: Decorator (Structural) — Decorator.
 * <p>
 * Insurance, signature, fragile handling and Saturday delivery can be combined freely.
 * Subclassing every combination (InsuredFragileSignatureQuote ...) would explode, so each
 * option wraps another Quote, adds its own fee/description and delegates the rest.
 */
public abstract class QuoteDecorator implements Quote {
    protected final Quote wrapped;

    protected QuoteDecorator(Quote wrapped) {
        this.wrapped = wrapped;
    }

    @Override public Carrier getCarrier() { return wrapped.getCarrier(); }
    @Override public CarrierService getService() { return wrapped.getService(); }
    @Override public double getBaseCost() { return wrapped.getBaseCost(); }
    @Override public int getEstimatedDays() { return wrapped.getEstimatedDays(); }
    @Override public double getInsuredValue() { return wrapped.getInsuredValue(); }
    @Override public String getDescription() { return wrapped.getDescription(); }
    @Override public double getCost() { return wrapped.getCost(); }
    @Override public List<String> getBreakdown() { return wrapped.getBreakdown(); }
}
