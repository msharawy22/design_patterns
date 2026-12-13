package com.parcelhub.carrier.ecoship;

import com.parcelhub.carrier.SimulationProfile;
import com.parcelhub.carrier.TrackingScriptGenerator;
import com.parcelhub.tracking.TrackingEventType;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * PATTERN: Adapter — Adaptee.
 * Simulates EcoShip's REST/JSON API: requests and responses are untyped maps
 * (decoded JSON) with epoch-millisecond timestamps and word-based statuses.
 */
public class EcoShipRestClient {
    private final Map<String, List<Map<String, Object>>> timelines = new HashMap<>();
    private final Map<String, Integer> visible = new HashMap<>();

    /** body keys: ref, from, to, startMillis (Long), sla (Integer), scenario (String). */
    public void postShipment(Map<String, Object> body) {
        String ref = (String) body.get("ref");
        LocalDateTime start = LocalDateTime.ofEpochSecond((Long) body.get("startMillis") / 1000, 0, ZoneOffset.UTC);
        SimulationProfile profile = SimulationProfile.valueOf((String) body.get("scenario"));
        List<Map<String, Object>> timeline = new ArrayList<>();
        for (TrackingScriptGenerator.Step s : TrackingScriptGenerator.generate((String) body.get("from"),
                (String) body.get("to"), start, (Integer) body.get("sla"), profile)) {
            Map<String, Object> json = new LinkedHashMap<>();
            json.put("epochMillis", s.time.toEpochSecond(ZoneOffset.UTC) * 1000);
            json.put("status", status(s.type));
            json.put("city", s.city);
            json.put("note", s.note);
            timeline.add(json);
        }
        timelines.put(ref, timeline);
        visible.put(ref, 0);
    }

    public boolean tick(String ref) {
        List<Map<String, Object>> t = timelines.get(ref);
        if (t == null || visible.get(ref) >= t.size()) return false;
        visible.put(ref, visible.get(ref) + 1);
        return true;
    }

    public List<Map<String, Object>> getTimeline(String ref) {
        List<Map<String, Object>> t = timelines.get(ref);
        return t == null ? new ArrayList<>() : new ArrayList<>(t.subList(0, visible.get(ref)));
    }

    private static String status(TrackingEventType t) {
        switch (t) {
            case PICKED_UP: return "COLLECTED";
            case IN_TRANSIT: return "MOVING";
            case ARRIVED_AT_HUB: return "AT_DEPOT";
            case OUT_FOR_DELIVERY: return "WITH_COURIER";
            case DELIVERED: return "HANDED_OVER";
            case EXCEPTION: return "PROBLEM";
            default: return "PROBLEM_FIXED";
        }
    }
}
