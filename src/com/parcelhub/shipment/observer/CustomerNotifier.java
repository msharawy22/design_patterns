package com.parcelhub.shipment.observer;

import com.parcelhub.core.DataStore;
import com.parcelhub.core.Fmt;
import com.parcelhub.model.Address;
import com.parcelhub.model.User;
import com.parcelhub.notify.SmsChannel;
import com.parcelhub.shipment.Shipment;

import java.util.Optional;

/**
 * PATTERN: Observer — ConcreteObserver: publishes customer-facing updates.
 * If the recipient has a platform account, the message goes through that user's preferred
 * channel (chosen by the Factory Method); otherwise an SMS is sent to the address phone.
 */
public class CustomerNotifier implements ShipmentObserver {

    @Override
    public void update(ShipmentUpdate u) {
        if (!u.isStateChange()) return;
        Shipment s = u.getShipment();
        String text = messageFor(u);
        if (text == null) return;
        String subject = "Parcel " + s.getTrackingNumber() + ": " + u.getNewState();
        Address r = s.getRecipient();
        Optional<User> account = DataStore.getInstance().findUserByEmail(r.getEmail());
        if (account.isPresent()) {
            account.get().notify(subject, text);
        } else {
            new SmsChannel().send(r.getContactName(), null, r.getEmail(), r.getPhone(), subject, text);
        }
    }

    private String messageFor(ShipmentUpdate u) {
        Shipment s = u.getShipment();
        String from = s.getSender().getContactName();
        switch (u.getNewState()) {
            case "Label created":
                return "Your parcel from " + from + " is booked with " + s.getCarrier().getName()
                        + ". Expected by " + Fmt.dateTime(s.getPromisedBy()) + ".";
            case "In transit":
                return u.getPreviousState().equals("Exception")
                        ? "Good news: the delivery issue was resolved and your parcel is moving again."
                        : "Your parcel from " + from + " was collected and is on its way.";
            case "Out for delivery":
                return "Your parcel is out for delivery today with " + s.getCarrier().getName() + ".";
            case "Delivered":
                return "Your parcel was delivered. You can request a return within 14 days.";
            case "Exception":
                return "Delivery issue: " + (u.getEvent() == null ? u.getReason() : u.getEvent().getDetail()) + ".";
            case "Cancelled":
                return "The shipment from " + from + " was cancelled by the sender.";
            default:
                return null;
        }
    }
}
