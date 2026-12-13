package com.parcelhub.carrier;

import com.parcelhub.tracking.TrackingEvent;

import java.time.LocalDateTime;
import java.util.List;

/**
 * PATTERN: Adapter — Target interface.
 * PATTERN: Abstract Factory — AbstractProduct #3.
 * <p>
 * The platform only understands normalized {@link TrackingEvent}s. Each courier's
 * real (simulated) API speaks a different format (CSV, XML, JSON maps), so every
 * courier factory returns an adapter that implements this interface.
 */
public interface CarrierTrackingFeed {
    /** Registers a booked shipment with the courier's system. */
    void registerShipment(String trackingNumber, String originCity, String destinationCity,
                          LocalDateTime start, int promisedDays, SimulationProfile profile);

    /** Simulation only: lets the courier produce its next scan. Returns false when no more scans remain. */
    boolean releaseNextEvent(String trackingNumber);

    /** All scans the courier has published so far, converted to the platform's format. */
    List<TrackingEvent> fetchEvents(String trackingNumber);

    /** Name of the vendor format being adapted (for display/documentation). */
    String getVendorFormat();
}
