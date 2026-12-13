package com.parcelhub.shipment.observer;

import com.parcelhub.shipment.Shipment;

/** Subscribes the default observers to a newly created (or cloned) shipment. */
public final class StandardObservers {
    private StandardObservers() {
    }

    public static void attachTo(Shipment s) {
        if (!s.isReturnShipment()) {
            s.attach(new CustomerNotifier());
        }
        s.attach(new MerchantNotifier());
        s.attach(new ExceptionMonitor());
    }
}
