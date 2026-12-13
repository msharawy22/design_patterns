package com.parcelhub.returns;

/** PATTERN: Chain of Responsibility — ConcreteHandler: only delivered shipments can be returned. */
public class DeliveredStatusHandler extends ReturnEligibilityHandler {
    @Override
    protected String name() {
        return "Delivery status";
    }

    @Override
    protected String check(ReturnRequest r) {
        if (r.getOriginal().isReturnShipment()) return "a return shipment cannot itself be returned";
        return r.getOriginal().getState().canStartReturn() ? null
                : "shipment is '" + r.getOriginal().getStateName() + "', not 'Delivered'";
    }
}
