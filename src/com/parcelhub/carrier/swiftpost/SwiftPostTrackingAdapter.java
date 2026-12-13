package com.parcelhub.carrier.swiftpost;

import com.parcelhub.carrier.CarrierTrackingFeed;
import com.parcelhub.carrier.SimulationProfile;
import com.parcelhub.tracking.TrackingEvent;
import com.parcelhub.tracking.TrackingEventType;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * PATTERN: Adapter (Structural) — Adapter.
 * Translates platform calls to SwiftPost's XML service and parses its XML scans.
 */
public class SwiftPostTrackingAdapter implements CarrierTrackingFeed {
    private static final Pattern EVENT = Pattern.compile("<ev t=\"([^\"]+)\" c=\"(\\d+)\" l=\"([^\"]+)\">([^<]*)</ev>");
    private final SwiftPostXmlService service;

    public SwiftPostTrackingAdapter(SwiftPostXmlService service) {
        this.service = service;
    }

    @Override
    public void registerShipment(String trackingNumber, String originCity, String destinationCity,
                                 LocalDateTime start, int promisedDays, SimulationProfile profile) {
        String scenario;
        switch (profile) {
            case LATE: scenario = "D"; break;
            case EXCEPTION_RESOLVED: scenario = "F"; break;
            case LOST: scenario = "L"; break;
            default: scenario = "N";
        }
        service.registerItem(trackingNumber, originCity, destinationCity, start.toEpochSecond(ZoneOffset.UTC), promisedDays, scenario);
    }

    @Override
    public boolean releaseNextEvent(String trackingNumber) {
        return service.advance(trackingNumber);
    }

    @Override
    public List<TrackingEvent> fetchEvents(String trackingNumber) {
        List<TrackingEvent> events = new ArrayList<>();
        Matcher m = EVENT.matcher(service.trackXml(trackingNumber));
        while (m.find()) {
            events.add(new TrackingEvent(LocalDateTime.parse(m.group(1), SwiftPostXmlService.TS), map(m.group(2)),
                    m.group(3), m.group(4), m.group(2), "SwiftPost XML service"));
        }
        return events;
    }

    private TrackingEventType map(String code) {
        switch (code) {
            case "01": return TrackingEventType.PICKED_UP;
            case "02": return TrackingEventType.IN_TRANSIT;
            case "03": return TrackingEventType.ARRIVED_AT_HUB;
            case "04": return TrackingEventType.OUT_FOR_DELIVERY;
            case "05": return TrackingEventType.DELIVERED;
            case "90": return TrackingEventType.EXCEPTION;
            case "91": return TrackingEventType.EXCEPTION_RESOLVED;
            default: throw new IllegalArgumentException("Unknown SwiftPost code " + code);
        }
    }

    @Override
    public String getVendorFormat() {
        return "XML <ev> elements with numeric codes (01-05, 90, 91)";
    }
}
