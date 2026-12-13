package com.parcelhub.shipment.observer;

import java.time.LocalDateTime;

/** An open or resolved delivery exception shown on the dispatch dashboard. */
public class ExceptionAlert {
    private final LocalDateTime raisedAt;
    private final String shipmentId;
    private final String trackingNumber;
    private final String carrier;
    private final String detail;
    private final String severity;
    private boolean resolved;
    private LocalDateTime resolvedAt;

    public ExceptionAlert(LocalDateTime raisedAt, String shipmentId, String trackingNumber, String carrier,
                          String detail, String severity) {
        this.raisedAt = raisedAt;
        this.shipmentId = shipmentId;
        this.trackingNumber = trackingNumber;
        this.carrier = carrier;
        this.detail = detail;
        this.severity = severity;
    }

    public void resolve(LocalDateTime when) {
        this.resolved = true;
        this.resolvedAt = when;
    }

    public LocalDateTime getRaisedAt() { return raisedAt; }
    public String getShipmentId() { return shipmentId; }
    public String getTrackingNumber() { return trackingNumber; }
    public String getCarrier() { return carrier; }
    public String getDetail() { return detail; }
    public String getSeverity() { return severity; }
    public boolean isResolved() { return resolved; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
}
