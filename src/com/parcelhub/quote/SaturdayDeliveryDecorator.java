package com.parcelhub.quote;

import com.parcelhub.core.Fmt;

import java.util.List;

/** PATTERN: Decorator — ConcreteDecorator: Saturday delivery, flat 25 EGP. */
public class SaturdayDeliveryDecorator extends QuoteDecorator {
    private static final double FEE = 25.0;

    public SaturdayDeliveryDecorator(Quote wrapped) {
        super(wrapped);
    }

    @Override
    public double getCost() {
        return Fmt.round2(wrapped.getCost() + FEE);
    }

    @Override
    public String getDescription() {
        return wrapped.getDescription() + " + Saturday";
    }

    @Override
    public List<String> getBreakdown() {
        List<String> lines = wrapped.getBreakdown();
        lines.add("+" + Fmt.money(FEE) + "  Saturday delivery");
        return lines;
    }
}
