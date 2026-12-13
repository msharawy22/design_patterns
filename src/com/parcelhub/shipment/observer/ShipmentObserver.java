package com.parcelhub.shipment.observer;

/**
 * PATTERN: Observer (Behavioral) — Observer.
 * <p>
 * When a courier scan changes a shipment, several independent parties must react: the
 * customer gets an SMS, the merchant gets an e-mail for problems, dispatch gets an exception
 * alert, and a return request completes when its return parcel arrives. The Shipment (Subject)
 * only knows this small interface, so new reactions can be added without touching it.
 */
public interface ShipmentObserver {
    void update(ShipmentUpdate update);
}
