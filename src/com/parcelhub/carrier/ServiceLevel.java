package com.parcelhub.carrier;

public enum ServiceLevel {
    SAME_DAY("Same day"),
    EXPRESS("Express"),
    STANDARD("Standard"),
    ECONOMY("Economy");

    private final String label;

    ServiceLevel(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
