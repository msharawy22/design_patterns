package com.parcelhub.shipment.observer;

import com.parcelhub.returns.ReturnRequest;

/**
 * PATTERN: Observer — ConcreteObserver attached only to return shipments.
 * When the return parcel is delivered back, it completes the return request and moves the
 * original shipment to "Returned" — without the tracking code knowing anything about returns.
 */
public class ReturnCompletionObserver implements ShipmentObserver {
    private final ReturnRequest request;

    public ReturnCompletionObserver(ReturnRequest request) {
        this.request = request;
    }

    @Override
    public void update(ShipmentUpdate u) {
        if (u.isStateChange() && u.getNewState().equals("Delivered")) {
            request.complete();
        }
    }
}
