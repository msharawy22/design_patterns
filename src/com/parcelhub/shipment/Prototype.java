package com.parcelhub.shipment;

/**
 * PATTERN: Prototype (Creational) — Prototype interface.
 * Objects that can produce an independent deep copy of themselves.
 */
public interface Prototype<T> {
    T copy();
}
