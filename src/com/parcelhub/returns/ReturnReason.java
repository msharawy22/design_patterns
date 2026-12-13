package com.parcelhub.returns;

public enum ReturnReason {
    DAMAGED_ON_ARRIVAL("Arrived damaged", true),
    WRONG_ITEM("Wrong item sent", true),
    NOT_AS_DESCRIBED("Not as described", true),
    CHANGED_MIND("Changed my mind", false);

    private final String label;
    private final boolean merchantFault;

    ReturnReason(String label, boolean merchantFault) {
        this.label = label;
        this.merchantFault = merchantFault;
    }

    /** When true the merchant pays return postage and the longer 30-day window applies. */
    public boolean isMerchantFault() {
        return merchantFault;
    }

    @Override
    public String toString() {
        return label;
    }
}
