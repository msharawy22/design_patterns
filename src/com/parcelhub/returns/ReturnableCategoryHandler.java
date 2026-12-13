package com.parcelhub.returns;

import com.parcelhub.shipment.Parcel;

/**
 * PATTERN: Chain of Responsibility — ConcreteHandler: perishable and hygiene goods can only be
 * returned when the merchant is at fault. Uses the Composite to inspect every parcel in a bundle.
 */
public class ReturnableCategoryHandler extends ReturnEligibilityHandler {
    @Override
    protected String name() {
        return "Item category";
    }

    @Override
    protected String check(ReturnRequest r) {
        if (r.getReason().isMerchantFault()) return null;
        for (Parcel p : r.getOriginal().getContents().getParcels()) {
            if (!p.getCategory().isReturnable()) {
                return "'" + p.getName() + "' is " + p.getCategory() + " and cannot be returned for '" + r.getReason() + "'";
            }
        }
        return null;
    }
}
