package com.parcelhub.carrier.swiftpost;

import com.parcelhub.carrier.SimulationProfile;
import com.parcelhub.carrier.TrackingScriptGenerator;
import com.parcelhub.tracking.TrackingEventType;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * PATTERN: Adapter — Adaptee.
 * Simulates SwiftPost's XML tracking service. Items are "barcodes", the start time is
 * passed as epoch seconds, and scans come back as an XML document with numeric codes.
 */
public class SwiftPostXmlService {
    static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Map<String, List<String>> scripted = new HashMap<>();
    private final Map<String, Integer> published = new HashMap<>();

    /** scenario: "N" normal, "D" delayed, "F" failed attempt, "L" lost. */
    public void registerItem(String barcode, String origin, String destination, long startEpochSeconds, int days, String scenario) {
        SimulationProfile profile = "D".equals(scenario) ? SimulationProfile.LATE
                : "F".equals(scenario) ? SimulationProfile.EXCEPTION_RESOLVED
                : "L".equals(scenario) ? SimulationProfile.LOST : SimulationProfile.ON_TIME;
        LocalDateTime start = LocalDateTime.ofInstant(Instant.ofEpochSecond(startEpochSeconds), ZoneOffset.UTC);
        List<String> xmlEvents = new ArrayList<>();
        for (TrackingScriptGenerator.Step s : TrackingScriptGenerator.generate(origin, destination, start, days, profile)) {
            xmlEvents.add("<ev t=\"" + TS.format(s.time) + "\" c=\"" + code(s.type) + "\" l=\"" + s.city + "\">" + s.note + "</ev>");
        }
        scripted.put(barcode, xmlEvents);
        published.put(barcode, 0);
    }

    public boolean advance(String barcode) {
        List<String> ev = scripted.get(barcode);
        if (ev == null || published.get(barcode) >= ev.size()) return false;
        published.put(barcode, published.get(barcode) + 1);
        return true;
    }

    public String trackXml(String barcode) {
        StringBuilder sb = new StringBuilder("<track barcode=\"").append(barcode).append("\">");
        List<String> ev = scripted.get(barcode);
        if (ev != null) {
            for (String e : ev.subList(0, published.get(barcode))) sb.append(e);
        }
        return sb.append("</track>").toString();
    }

    private static String code(TrackingEventType t) {
        switch (t) {
            case PICKED_UP: return "01";
            case IN_TRANSIT: return "02";
            case ARRIVED_AT_HUB: return "03";
            case OUT_FOR_DELIVERY: return "04";
            case DELIVERED: return "05";
            case EXCEPTION: return "90";
            default: return "91";
        }
    }
}
