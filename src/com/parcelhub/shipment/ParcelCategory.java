package com.parcelhub.shipment;

public enum ParcelCategory {
    GENERAL("General goods", true),
    ELECTRONICS("Electronics", true),
    CLOTHING("Clothing", true),
    DOCUMENTS("Documents", true),
    COSMETICS_HYGIENE("Cosmetics / hygiene", false),
    PERISHABLE("Perishable food", false);

    private final String label;
    private final boolean returnable;

    ParcelCategory(String label, boolean returnable) {
        this.label = label;
        this.returnable = returnable;
    }

    /** False for categories that cannot be returned unless they arrived damaged or wrong. */
    public boolean isReturnable() {
        return returnable;
    }

    @Override
    public String toString() {
        return label;
    }
}
