package com.parcelhub.returns;

import com.parcelhub.core.DataStore;

/** PATTERN: Chain of Responsibility — ConcreteHandler: one active return per shipment. */
public class DuplicateReturnHandler extends ReturnEligibilityHandler {
    @Override
    protected String name() {
        return "Duplicate check";
    }

    @Override
    protected String check(ReturnRequest r) {
        for (ReturnRequest other : DataStore.getInstance().getReturns()) {
            if (other != r && other.getOriginal() == r.getOriginal()
                    && (other.getStatus() == ReturnStatus.APPROVED || other.getStatus() == ReturnStatus.COMPLETED)) {
                return "return " + other.getId() + " already exists for this shipment";
            }
        }
        return null;
    }
}
