package com.parcelhub.pickup;

public enum PickupSlot {
    MORNING("09:00-12:00", 9),
    AFTERNOON("12:00-15:00", 12),
    EVENING("15:00-18:00", 15);

    private final String label;
    private final int startHour;

    PickupSlot(String label, int startHour) {
        this.label = label;
        this.startHour = startHour;
    }

    public int getStartHour() {
        return startHour;
    }

    @Override
    public String toString() {
        return label;
    }
}
