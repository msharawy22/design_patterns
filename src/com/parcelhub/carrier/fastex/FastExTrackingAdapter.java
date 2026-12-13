package com.parcelhub.carrier.fastex;

import com.parcelhub.carrier.CarrierTrackingFeed;
import com.parcelhub.carrier.SimulationProfile;
import com.parcelhub.tracking.TrackingEvent;
import com.parcelhub.tracking.TrackingEventType;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * PATTERN: Adapter (Structural) — Adapter.
 * Converts the platform's tracking calls into FastEx legacy calls, and FastEx's
 * pipe-separated CSV scans back into normalized {@link TrackingEvent}s.
 */
public class FastExTrackingAdapter implements CarrierTrackingFeed {
    private final FastExLegacyApi api;

    public FastExTrackingAdapter(FastExLegacyApi api) {
        this.api = api;
    }

    @Override
    public void registerShipment(String trackingNumber, String originCity, String destinationCity,
                                 LocalDateTime start, int promisedDays, SimulationProfile profile) {
        api.createConsignment(trackingNumber, originCity, destinationCity,
                FastExLegacyApi.TS.format(start), promisedDays, profile.ordinal());
    }

    @Override
    public boolean releaseNextEvent(String trackingNumber) {
        return api.simulateScan(trackingNumber);
    }

    @Override
    public List<TrackingEvent> fetchEvents(String trackingNumber) {
        List<TrackingEvent> events = new ArrayList<>();
        String csv = api.pullCsv(trackingNumber);
        if (csv.isEmpty()) return events;
        for (String line : csv.split("\n")) {
            String[] p = line.split("\\|", 4);
            events.add(new TrackingEvent(LocalDateTime.parse(p[0], FastExLegacyApi.TS), map(p[1]), p[2], p[3], p[1], "FastEx CSV feed"));
        }
        return events;
    }

    private TrackingEventType map(String code) {
        switch (code) {
            case "PU": return TrackingEventType.PICKED_UP;
            case "DEP": return TrackingEventType.IN_TRANSIT;
            case "ARR": return TrackingEventType.ARRIVED_AT_HUB;
            case "OFD": return TrackingEventType.OUT_FOR_DELIVERY;
            case "POD": return TrackingEventType.DELIVERED;
            case "EXC": return TrackingEventType.EXCEPTION;
            case "RES": return TrackingEventType.EXCEPTION_RESOLVED;
            default: throw new IllegalArgumentException("Unknown FastEx code " + code);
        }
    }

    @Override
    public String getVendorFormat() {
        return "Pipe-separated CSV (PU/DEP/ARR/OFD/POD/EXC/RES)";
    }
}
