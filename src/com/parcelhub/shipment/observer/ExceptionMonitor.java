package com.parcelhub.shipment.observer;

import com.parcelhub.core.DataStore;
import com.parcelhub.model.Role;
import com.parcelhub.model.User;
import com.parcelhub.shipment.Shipment;
import com.parcelhub.tracking.TrackingEventType;

/**
 * PATTERN: Observer — ConcreteObserver: identifies delivery exceptions, classifies their
 * severity, raises dashboard alerts for dispatch staff and closes them when resolved.
 */
public class ExceptionMonitor implements ShipmentObserver {

    @Override
    public void update(ShipmentUpdate u) {
        DataStore store = DataStore.getInstance();
        Shipment s = u.getShipment();
        if (u.getNewState().equals("Exception") && u.isStateChange()) {
            String detail = u.getEvent() == null ? u.getReason() : u.getEvent().getDetail();
            String severity = detail != null && detail.toLowerCase().contains("not found") ? "HIGH (possible loss)"
                    : detail != null && detail.toLowerCase().contains("damage") ? "HIGH (damage)" : "MEDIUM";
            store.getExceptionAlerts().add(0, new ExceptionAlert(u.getEvent() == null ? store.now() : u.getEvent().getTime(),
                    s.getId(), s.getTrackingNumber(), s.getCarrier().getName(), detail, severity));
            for (User user : store.getUsers()) {
                if (user.getRole() == Role.DISPATCH) {
                    user.notify("Exception " + severity + ": " + s.getTrackingNumber(), detail);
                }
            }
        } else if (u.getPreviousState().equals("Exception") && u.isStateChange()
                || (u.getEvent() != null && u.getEvent().getType() == TrackingEventType.EXCEPTION_RESOLVED)) {
            for (ExceptionAlert a : store.getExceptionAlerts()) {
                if (a.getShipmentId().equals(s.getId()) && !a.isResolved()) {
                    a.resolve(u.getEvent() == null ? store.now() : u.getEvent().getTime());
                }
            }
        }
    }
}
