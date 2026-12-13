package com.parcelhub.quote;

import com.parcelhub.core.Fmt;

import java.util.List;

/** PATTERN: Decorator — ConcreteDecorator: fragile handling, +10% of the courier base price. */
public class FragileHandlingDecorator extends QuoteDecorator {
    public FragileHandlingDecorator(Quote wrapped) {
        super(wrapped);
    }

    private double fee() {
        return Fmt.round2(wrapped.getBaseCost() * 0.10);
    }

    @Override
    public double getCost() {
        return Fmt.round2(wrapped.getCost() + fee());
    }

    @Override
    public String getDescription() {
        return wrapped.getDescription() + " + Fragile";
    }

    @Override
    public List<String> getBreakdown() {
        List<String> lines = wrapped.getBreakdown();
        lines.add("+" + Fmt.money(fee()) + "  Fragile handling (10% of base)");
        return lines;
    }
}
