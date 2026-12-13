package com.parcelhub.carrier.fastex;

import com.parcelhub.carrier.SimulationProfile;
import com.parcelhub.carrier.TrackingScriptGenerator;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * PATTERN: Adapter — Adaptee.
 * Simulates FastEx's old web service: consignments are identified by an "AWB" and
 * scans are returned as pipe-separated CSV lines with FastEx's own status codes
 * (PU, DEP, ARR, OFD, POD, EXC, RES). Its interface is incompatible with the platform.
 */
public class FastExLegacyApi {
    static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final Map<String, List<String>> scripted = new HashMap<>();
    private final Map<String, Integer> published = new HashMap<>();

    /** riskFlag: 0 = normal, 1 = delay, 2 = failed attempt, 3 = lost. */
    public void createConsignment(String awb, String fromCity, String toCity, String pickupIso, int slaDays, int riskFlag) {
        SimulationProfile profile = SimulationProfile.values()[riskFlag];
        List<String> lines = new ArrayList<>();
        for (TrackingScriptGenerator.Step step : TrackingScriptGenerator.generate(fromCity, toCity,
                LocalDateTime.parse(pickupIso, TS), slaDays, profile)) {
            lines.add(TS.format(step.time) + "|" + toFastExCode(step.type) + "|" + step.city + "|" + step.note);
        }
        scripted.put(awb, lines);
        published.put(awb, 0);
    }

    public boolean simulateScan(String awb) {
        List<String> lines = scripted.get(awb);
        if (lines == null) return false;
        int count = published.get(awb);
        if (count >= lines.size()) return false;
        published.put(awb, count + 1);
        return true;
    }

    /** Returns every published scan as "timestamp|CODE|city|remark" separated by new lines. */
    public String pullCsv(String awb) {
        List<String> lines = scripted.get(awb);
        if (lines == null) return "";
        return String.join("\n", lines.subList(0, published.get(awb)));
    }

    private static String toFastExCode(com.parcelhub.tracking.TrackingEventType t) {
        switch (t) {
            case PICKED_UP: return "PU";
            case IN_TRANSIT: return "DEP";
            case ARRIVED_AT_HUB: return "ARR";
            case OUT_FOR_DELIVERY: return "OFD";
            case DELIVERED: return "POD";
            case EXCEPTION: return "EXC";
            default: return "RES";
        }
    }
}
