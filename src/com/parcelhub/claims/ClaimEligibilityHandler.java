package com.parcelhub.claims;

import com.parcelhub.core.DataStore;
import com.parcelhub.shipment.Shipment;
import com.parcelhub.tracking.TrackingEvent;
import com.parcelhub.tracking.TrackingEventType;


/** PATTERN: Chain of Responsibility — ConcreteHandler: rejects claims that break the claim rules. */
public class ClaimEligibilityHandler extends ClaimHandler {

    @Override
    protected boolean process(Claim c) {
        String problem = findProblem(c);
        if (problem != null) {
            c.addTrail("x Eligibility: " + problem);
            c.reject("System");
            return true;
        }
        c.addTrail("v Eligibility: " + c.getType() + " claim is valid");
        return false;
    }

    private String findProblem(Claim c) {
        Shipment s = c.getShipment();
        String state = s.getStateName();
        double amount = c.getClaimedAmount();
        if (!(amount > 0) || Double.isInfinite(amount)) return "amount must be a number greater than zero";
        for (Claim other : DataStore.getInstance().getClaims()) {
            if (other == c || other.getShipment() != s || other.getStatus() == ClaimStatus.REJECTED) continue;
            if (other.getType() == c.getType()) {
                return "claim " + other.getId() + " of this type already exists";
            }
            // a parcel is either damaged or lost, never both: the two share one liability cap
            if (c.getType() != ClaimType.LATE && other.getType() != ClaimType.LATE) {
                return "claim " + other.getId() + " (" + other.getType() + ") already covers loss/damage of this parcel";
            }
        }
        switch (c.getType()) {
            case DAMAGED:
                if (!(state.equals("Delivered") || state.equals("Returned") || state.equals("Exception")))
                    return "damage claims need a delivered parcel or an open exception (now '" + state + "')";
                if (c.getDescription().length() < 15) return "describe the damage (at least 15 characters)";
                if (s.getDeliveredAt() != null
                        && DataStore.getInstance().now().isAfter(s.getDeliveredAt().plusDays(7)))
                    return "damage must be reported within 7 days of delivery";
                return null;
            case LOST:
                if (s.isDelivered()) return "courier recorded a delivery for this parcel";
                TrackingEvent last = s.getLastEvent();
                boolean missing = state.equals("Exception") && last != null && last.getType() == TrackingEventType.EXCEPTION
                        && last.getDetail().toLowerCase().contains("not found");
                boolean overdue = s.getPromisedBy() != null && !s.getState().isTerminal()
                        && DataStore.getInstance().now().isAfter(s.getPromisedBy().plusDays(3))
                        && !state.equals("Created") && !state.equals("Label created") && !state.equals("Pickup scheduled");
                return missing || overdue ? null : "parcel is not reported missing and is not 3+ days overdue";
            case LATE:
            default:
                if (!s.isDelivered()) return "late claims can be filed once the parcel has been delivered";
                if (!s.isLate()) return "the parcel was not delivered after its promised date";
                return null;
        }
    }
}
