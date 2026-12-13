package com.parcelhub.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Simulated geography: city coordinates used to estimate road distance for quotes. */
public final class CityDirectory {
    private static final Map<String, double[]> CITIES = new LinkedHashMap<>();

    static {
        CITIES.put("Cairo", new double[]{30.0444, 31.2357});
        CITIES.put("Giza", new double[]{30.0131, 31.2089});
        CITIES.put("Alexandria", new double[]{31.2001, 29.9187});
        CITIES.put("Mansoura", new double[]{31.0409, 31.3785});
        CITIES.put("Tanta", new double[]{30.7865, 31.0004});
        CITIES.put("Zagazig", new double[]{30.5877, 31.5020});
        CITIES.put("Ismailia", new double[]{30.5965, 32.2715});
        CITIES.put("Port Said", new double[]{31.2653, 32.3019});
        CITIES.put("Suez", new double[]{29.9668, 32.5498});
        CITIES.put("Hurghada", new double[]{27.2579, 33.8116});
        CITIES.put("Assiut", new double[]{27.1809, 31.1837});
        CITIES.put("Luxor", new double[]{25.6872, 32.6396});
        CITIES.put("Aswan", new double[]{24.0889, 32.8998});
    }

    private CityDirectory() {
    }

    public static boolean isKnown(String city) {
        return city != null && CITIES.containsKey(city);
    }

    public static List<String> cities() {
        return Collections.unmodifiableList(new ArrayList<>(CITIES.keySet()));
    }

    /** Great-circle distance multiplied by a road factor; minimum 8 km for intra-city deliveries. */
    public static double distanceKm(String from, String to) {
        double[] a = CITIES.get(from);
        double[] b = CITIES.get(to);
        if (a == null || b == null) {
            throw new IllegalArgumentException("Unknown city: " + (a == null ? from : to));
        }
        double r = 6371.0;
        double dLat = Math.toRadians(b[0] - a[0]);
        double dLon = Math.toRadians(b[1] - a[1]);
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(a[0])) * Math.cos(Math.toRadians(b[0])) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double km = 2 * r * Math.asin(Math.sqrt(h)) * 1.25;
        return Math.max(8.0, Math.round(km * 10) / 10.0);
    }
}
