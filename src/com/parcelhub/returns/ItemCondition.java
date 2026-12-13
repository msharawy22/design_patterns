package com.parcelhub.returns;

public enum ItemCondition {
    UNOPENED("Unopened, original packaging"),
    OPENED("Opened / used"),
    DAMAGED("Damaged");

    private final String label;

    ItemCondition(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
