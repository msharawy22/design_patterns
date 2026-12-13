package com.parcelhub.returns;

/** PATTERN: Chain of Responsibility — ConcreteHandler: change-of-mind returns must be unopened. */
public class ItemConditionHandler extends ReturnEligibilityHandler {
    @Override
    protected String name() {
        return "Item condition";
    }

    @Override
    protected String check(ReturnRequest r) {
        if (r.getReason() == ReturnReason.CHANGED_MIND && r.getCondition() != ItemCondition.UNOPENED) {
            return "change-of-mind returns must be unopened";
        }
        if (r.getReason() == ReturnReason.DAMAGED_ON_ARRIVAL && r.getComment().trim().length() < 10) {
            return "describe the damage (at least 10 characters)";
        }
        return null;
    }
}
