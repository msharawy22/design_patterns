package com.parcelhub.quote;

import com.parcelhub.carrier.Carrier;
import com.parcelhub.carrier.CarrierService;
import com.parcelhub.core.Fmt;

import java.util.ArrayList;
import java.util.List;

/** PATTERN: Decorator — ConcreteComponent (the plain courier price). */
public class BaseQuote implements Quote {
    private final Carrier carrier;
    private final CarrierService service;
    private final double cost;
    private final int days;
    private final String rule;

    public BaseQuote(Carrier carrier, CarrierService service, double cost, int days, String rule) {
        this.carrier = carrier;
        this.service = service;
        this.cost = Fmt.round2(cost);
        this.days = days;
        this.rule = rule;
    }

    @Override public Carrier getCarrier() { return carrier; }
    @Override public CarrierService getService() { return service; }
    @Override public double getCost() { return cost; }
    @Override public double getBaseCost() { return cost; }
    @Override public int getEstimatedDays() { return days; }
    @Override public double getInsuredValue() { return 0; }

    @Override
    public String getDescription() {
        return carrier.getName() + " " + service.getName();
    }

    @Override
    public List<String> getBreakdown() {
        List<String> lines = new ArrayList<>();
        lines.add(Fmt.money(cost) + "  " + rule);
        return lines;
    }
}
