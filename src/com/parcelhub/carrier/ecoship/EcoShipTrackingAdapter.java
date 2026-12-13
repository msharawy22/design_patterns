package com.parcelhub.carrier.ecoship;

import com.parcelhub.carrier.CarrierTrackingFeed;
import com.parcelhub.carrier.SimulationProfile;
import com.parcelhub.tracking.TrackingEvent;
import com.parcelhub.tracking.TrackingEventType;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * PATTERN: Adapter (Structural) — Adapter.
 * Wraps EcoShip's JSON-map REST client behind the platform's tracking interface.
 */
public class EcoShipTrackingAdapter implements CarrierTrackingFeed {
    private final EcoShipRestClient client;

    public EcoShipTrackingAdapter(EcoShipRestClient client) {
        this.client = client;
    }

    @Override
    public void registerShipment(String trackingNumber, String originCity, String destinationCity,
                                 LocalDateTime start, int promisedDays, SimulationProfile profile) {
        Map<String, Object> body = new HashMap<>();
        body.put("ref", trackingNumber);
        body.put("from", originCity);
        body.put("to", destinationCity);
        body.put("startMillis", start.toEpochSecond(ZoneOffset.UTC) * 1000L);
        body.put("sla", promisedDays);
        body.put("scenario", profile.name());
        client.postShipment(body);
    }

    @Override
    public boolean releaseNextEvent(String trackingNumber) {
        return client.tick(trackingNumber);
    }

    @Override
    public List<TrackingEvent> fetchEvents(String trackingNumber) {
        List<TrackingEvent> events = new ArrayList<>();
        for (Map<String, Object> json : client.getTimeline(trackingNumber)) {
            long millis = (Long) json.get("epochMillis");
            String status = (String) json.get("status");
            events.add(new TrackingEvent(LocalDateTime.ofEpochSecond(millis / 1000, 0, ZoneOffset.UTC), map(status),
                    (String) json.get("city"), (String) json.get("note"), status, "EcoShip REST/JSON"));
        }
        return events;
    }

    private TrackingEventType map(String status) {
        switch (status) {
            case "COLLECTED": return TrackingEventType.PICKED_UP;
            case "MOVING": return TrackingEventType.IN_TRANSIT;
            case "AT_DEPOT": return TrackingEventType.ARRIVED_AT_HUB;
            case "WITH_COURIER": return TrackingEventType.OUT_FOR_DELIVERY;
            case "HANDED_OVER": return TrackingEventType.DELIVERED;
            case "PROBLEM": return TrackingEventType.EXCEPTION;
            case "PROBLEM_FIXED": return TrackingEventType.EXCEPTION_RESOLVED;
            default: throw new IllegalArgumentException("Unknown EcoShip status " + status);
        }
    }

    @Override
    public String getVendorFormat() {
        return "JSON maps with epoch millis and word statuses";
    }
}
