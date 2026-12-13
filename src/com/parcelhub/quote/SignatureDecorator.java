package com.parcelhub.quote;

import com.parcelhub.core.Fmt;

import java.util.List;

/** PATTERN: Decorator — ConcreteDecorator: signature on delivery, flat 8 EGP. */
public class SignatureDecorator extends QuoteDecorator {
    private static final double FEE = 8.0;

    public SignatureDecorator(Quote wrapped) {
        super(wrapped);
    }

    @Override
    public double getCost() {
        return Fmt.round2(wrapped.getCost() + FEE);
    }

    @Override
    public String getDescription() {
        return wrapped.getDescription() + " + Signature";
    }

    @Override
    public List<String> getBreakdown() {
        List<String> lines = wrapped.getBreakdown();
        lines.add("+" + Fmt.money(FEE) + "  Signature on delivery");
        return lines;
    }
}
