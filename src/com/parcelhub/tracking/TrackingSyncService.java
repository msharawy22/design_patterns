package com.parcelhub.tracking;

import com.parcelhub.carrier.CarrierTrackingFeed;
import com.parcelhub.core.DataStore;
import com.parcelhub.pickup.Pickup;
import com.parcelhub.pickup.PickupStatus;
import com.parcelhub.shipment.Shipment;

import java.util.ArrayList;
import java.util.List;

/**
 * Imports courier scans through each courier's Adapter and feeds them to the shipment,
 * whose State object decides what each scan means (and whose Observers react).
 */
public class TrackingSyncService {
    private final DataStore store = DataStore.getInstance();

    /**
     * @param advanceCarrier simulation: let the courier publish its next scan before importing.
     * @return the scans imported by this call.
     */
    public List<TrackingEvent> sync(Shipment s, boolean advanceCarrier) {
        String st = s.getStateName();
        if (st.equals("Created") || st.equals("Label created") || st.equals("Cancelled")) {
            throw new IllegalStateException("No courier activity for a shipment that is '" + st
                    + "'. Print the label and book a pickup first.");
        }
        CarrierTrackingFeed feed = s.getCarrier().getTrackingFeed();
        if (advanceCarrier) {
            if (st.equals("Pickup scheduled")) {
                Pickup p = s.getPickupId() == null ? null : store.findPickup(s.getPickupId());
                if (p == null || p.getStatus() != PickupStatus.CONFIRMED) {
                    throw new IllegalStateException("Dispatch must confirm pickup " + s.getPickupId()
                            + " before the courier can collect the parcel.");
                }
            }
            feed.releaseNextEvent(s.getTrackingNumber());
        }
        List<TrackingEvent> all = feed.fetchEvents(s.getTrackingNumber());
        List<TrackingEvent> fresh = new ArrayList<>(all.subList(Math.min(s.getImportedCarrierEvents(), all.size()), all.size()));
        s.setImportedCarrierEvents(all.size());
        for (TrackingEvent e : fresh) {
            s.applyTrackingEvent(e);
            if (e.getType() == TrackingEventType.PICKED_UP) completePickupIfCollected(s);
        }
        return fresh;
    }

    /** Imports every remaining scan (simulates the parcel's whole journey). */
    public List<TrackingEvent> syncToEnd(Shipment s) {
        List<TrackingEvent> all = new ArrayList<>();
        for (int guard = 0; guard < 20; guard++) {
            List<TrackingEvent> fresh = sync(s, true);
            if (fresh.isEmpty()) break;
            all.addAll(fresh);
        }
        return all;
    }

    public void reportException(Shipment s, String reason, String actor) {
        if (!s.getStateName().equals("In transit") && !s.getStateName().equals("Out for delivery")) {
            throw new IllegalStateException("Exceptions can only be reported for parcels in transit or out for delivery.");
        }
        s.applyTrackingEvent(new TrackingEvent(store.now(), TrackingEventType.EXCEPTION, s.getRecipient().getCity(),
                reason, "MANUAL", "Dispatch: " + actor));
    }

    public void resolveException(Shipment s, String note, String actor) {
        if (!s.getStateName().equals("Exception")) {
            throw new IllegalStateException("The shipment has no open exception.");
        }
        s.applyTrackingEvent(new TrackingEvent(store.now(), TrackingEventType.EXCEPTION_RESOLVED, s.getRecipient().getCity(),
                note, "MANUAL", "Dispatch: " + actor));
    }

    private void completePickupIfCollected(Shipment s) {
        Pickup p = s.getPickupId() == null ? null : store.findPickup(s.getPickupId());
        if (p == null) return;
        for (Shipment other : p.getShipments()) {
            if (other.getStateName().equals("Pickup scheduled")) return;
        }
        p.markCompleted();
    }
}
