package com.parcelhub.shipment;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * PATTERN: Prototype — Prototype registry (as in Lab 2).
 * Merchants save frequently repeated shipments ("Weekly order to Alexandria store") as named
 * prototypes and create new shipments by cloning them instead of re-entering every field.
 */
public class ShipmentTemplateRegistry {
    private final Map<String, Shipment> prototypes = new TreeMap<>();

    private static String key(String owner, String name) {
        return owner + "::" + name;
    }

    public void save(String owner, String name, Shipment source) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("Template name is required.");
        // The registered shipment itself is the prototype: copying it here would burn a SHP id and a
        // tracking number on an object that never enters the store, and later clones would claim to be
        // "copied from" that phantom id. create() deep-copies it, so the original is never shared.
        if (source.isReturnShipment()) throw new IllegalArgumentException("Return shipments cannot be saved as templates.");
        prototypes.put(key(owner, name.trim()), source);
    }

    public Shipment create(String owner, String name) {
        Shipment prototype = prototypes.get(key(owner, name));
        if (prototype == null) throw new IllegalArgumentException("No template named '" + name + "'.");
        return prototype.copy();
    }

    public Set<String> names(String owner) {
        Set<String> result = new TreeSet<>();
        String prefix = owner + "::";
        for (String k : prototypes.keySet()) {
            if (k.startsWith(prefix)) result.add(k.substring(prefix.length()));
        }
        return result;
    }

    public void clear() {
        prototypes.clear();
    }
}
