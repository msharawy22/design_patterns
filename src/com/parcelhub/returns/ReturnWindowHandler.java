package com.parcelhub.returns;

import com.parcelhub.core.DataStore;

import java.time.Duration;

/** PATTERN: Chain of Responsibility — ConcreteHandler: 14-day window (30 days for merchant faults). */
public class ReturnWindowHandler extends ReturnEligibilityHandler {
    public static final int STANDARD_DAYS = 14;
    public static final int MERCHANT_FAULT_DAYS = 30;

    @Override
    protected String name() {
        return "Return window";
    }

    @Override
    protected String check(ReturnRequest r) {
        int window = r.getReason().isMerchantFault() ? MERCHANT_FAULT_DAYS : STANDARD_DAYS;
        java.time.LocalDateTime delivered = r.getOriginal().getDeliveredAt();
        java.time.LocalDateTime now = DataStore.getInstance().now();
        if (!now.isAfter(delivered.plusDays(window))) return null;
        long days = Duration.between(delivered, now).toDays();
        return "delivered " + days + " days ago; window for '" + r.getReason() + "' is " + window + " days";
    }
}
