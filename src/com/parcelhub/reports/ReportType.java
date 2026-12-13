package com.parcelhub.reports;

/** The reports offered in the GUI; each creates its Template Method subclass. */
public enum ReportType {
    COSTS("Shipping costs"),
    PERFORMANCE("Delivery performance"),
    RETURNS_CLAIMS("Returns & claims");

    private final String label;

    ReportType(String label) {
        this.label = label;
    }

    public ShipmentReport create() {
        switch (this) {
            case COSTS: return new CostReport();
            case PERFORMANCE: return new DeliveryPerformanceReport();
            default: return new ReturnsClaimsReport();
        }
    }

    @Override
    public String toString() {
        return label;
    }
}
