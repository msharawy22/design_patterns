package com.parcelhub.quote;

import com.parcelhub.core.Fmt;

import java.util.List;

/** PATTERN: Decorator — ConcreteDecorator: 1.5% of declared value (min 10 EGP), raises liability to full value. */
public class InsuranceDecorator extends QuoteDecorator {
    private final double declaredValue;

    public InsuranceDecorator(Quote wrapped, double declaredValue) {
        super(wrapped);
        this.declaredValue = declaredValue;
    }

    private double fee() {
        return Fmt.round2(Math.max(10.0, declaredValue * 0.015));
    }

    @Override
    public double getCost() {
        return Fmt.round2(wrapped.getCost() + fee());
    }

    @Override
    public double getInsuredValue() {
        return declaredValue;
    }

    @Override
    public String getDescription() {
        return wrapped.getDescription() + " + Insurance";
    }

    @Override
    public List<String> getBreakdown() {
        List<String> lines = wrapped.getBreakdown();
        lines.add("+" + Fmt.money(fee()) + "  Insurance (1.5% of " + Fmt.money(declaredValue) + ", min 10)");
        return lines;
    }
}
