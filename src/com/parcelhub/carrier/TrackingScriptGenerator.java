package com.parcelhub.carrier;

import com.parcelhub.tracking.TrackingEventType;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Produces the sequence of scans a simulated courier will publish for one parcel.
 * Every vendor API stores these steps in its own proprietary format.
 */
public final class TrackingScriptGenerator {

    /** One raw scan before it is encoded in a vendor format. */
    public static final class Step {
        public final LocalDateTime time;
        public final TrackingEventType type;
        public final String city;
        public final String note;

        Step(LocalDateTime time, TrackingEventType type, String city, String note) {
            this.time = time;
            this.type = type;
            this.city = city;
            this.note = note;
        }
    }

    private TrackingScriptGenerator() {
    }

    public static List<Step> generate(String origin, String destination, LocalDateTime start,
                                      int promisedDays, SimulationProfile profile) {
        List<Step> steps = new ArrayList<>();
        String hub = origin.equals("Cairo") || destination.equals("Cairo") ? "Cairo Sorting Hub"
                : (destination.equals("Alexandria") ? "Alexandria Hub" : "Cairo Sorting Hub");

        LocalDateTime pickup = start.plusHours(2);
        steps.add(new Step(pickup, TrackingEventType.PICKED_UP, origin, "Parcel collected from shipper"));
        steps.add(new Step(pickup.plusHours(2), TrackingEventType.IN_TRANSIT, origin, "Departed origin facility"));

        LocalDateTime hubTime;
        LocalDateTime ofdTime;
        if (promisedDays <= 0) {
            hubTime = null;
            ofdTime = pickup.plusHours(3);
        } else {
            hubTime = pickup.plusHours(Math.max(8, promisedDays * 12L));
            steps.add(new Step(hubTime, TrackingEventType.ARRIVED_AT_HUB, hub, "Sorted at hub"));
            LocalDateTime nineAm = start.toLocalDate().plusDays(promisedDays).atTime(9, 0);
            ofdTime = nineAm.isAfter(hubTime.plusHours(1)) ? nineAm : hubTime.plusHours(1);
        }
        LocalDateTime afterHub = hubTime == null ? pickup.plusHours(3) : hubTime.plusHours(3);

        switch (profile) {
            case LATE:
                steps.add(new Step(afterHub, TrackingEventType.IN_TRANSIT, hub, "Delayed: high network volume"));
                ofdTime = ofdTime.plusDays(1);
                steps.add(new Step(ofdTime, TrackingEventType.OUT_FOR_DELIVERY, destination, "With courier for delivery"));
                steps.add(new Step(ofdTime.plusHours(4), TrackingEventType.DELIVERED, destination, "Delivered, signed by recipient"));
                break;
            case EXCEPTION_RESOLVED:
                steps.add(new Step(ofdTime, TrackingEventType.OUT_FOR_DELIVERY, destination, "With courier for delivery"));
                steps.add(new Step(ofdTime.plusHours(3), TrackingEventType.EXCEPTION, destination,
                        "Delivery attempt failed: recipient unreachable"));
                steps.add(new Step(ofdTime.plusHours(20), TrackingEventType.EXCEPTION_RESOLVED, destination,
                        "New delivery time agreed with recipient"));
                steps.add(new Step(ofdTime.plusHours(24), TrackingEventType.OUT_FOR_DELIVERY, destination, "Second delivery attempt"));
                steps.add(new Step(ofdTime.plusHours(27), TrackingEventType.DELIVERED, destination, "Delivered to recipient"));
                break;
            case LOST:
                steps.add(new Step(afterHub.plusHours(20), TrackingEventType.EXCEPTION, hub,
                        "Parcel not found at sorting hub - investigation opened"));
                break;
            case ON_TIME:
            default:
                steps.add(new Step(ofdTime, TrackingEventType.OUT_FOR_DELIVERY, destination, "With courier for delivery"));
                steps.add(new Step(ofdTime.plusHours(4), TrackingEventType.DELIVERED, destination, "Delivered, signed by recipient"));
                break;
        }
        return steps;
    }
}
