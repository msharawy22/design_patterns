package com.parcelhub.shipment.observer;

import com.parcelhub.core.DataStore;
import com.parcelhub.model.User;
import com.parcelhub.shipment.Shipment;

/** PATTERN: Observer — ConcreteObserver: tells the merchant about problems, deliveries and returns. */
public class MerchantNotifier implements ShipmentObserver {

    @Override
    public void update(ShipmentUpdate u) {
        if (!u.isStateChange()) return;
        Shipment s = u.getShipment();
        User merchant = DataStore.getInstance().findUser(s.getOwnerUsername());
        if (merchant == null) return;
        String prefix = s.isReturnShipment() ? "Return " : "";
        switch (u.getNewState()) {
            case "Exception":
                merchant.notify(prefix + "Exception on " + s.getTrackingNumber(),
                        "Courier reported: " + (u.getEvent() == null ? u.getReason() : u.getEvent().getDetail()));
                break;
            case "Delivered":
                merchant.notify(prefix + "Delivered: " + s.getTrackingNumber(),
                        s.isReturnShipment() ? "Returned goods reached your warehouse." :
                                "Delivered to " + s.getRecipient().getContactName() + (s.isLate() ? " (LATE)" : " on time") + ".");
                break;
            case "Returned":
                merchant.notify("Return completed for " + s.getId(), "The original shipment is now marked as returned.");
                break;
            default:
                break;
        }
    }
}
