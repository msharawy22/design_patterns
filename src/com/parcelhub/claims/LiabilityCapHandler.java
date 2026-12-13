package com.parcelhub.claims;

import com.parcelhub.core.DataStore;
import com.parcelhub.core.Fmt;
import com.parcelhub.shipment.Shipment;

/**
 * PATTERN: Chain of Responsibility — ConcreteHandler: limits the payable amount.
 * Late claims refund at most the shipping cost; loss/damage pays up to the declared value if
 * insured (InsuranceDecorator), otherwise up to the courier's liability cap.
 */
public class LiabilityCapHandler extends ClaimHandler {

    @Override
    protected boolean process(Claim c) {
        Shipment s = c.getShipment();
        double cap;
        String basis;
        if (c.getType() == ClaimType.LATE) {
            cap = s.getQuote().getBaseCost();          // delivery charge only, not add-on fees
            basis = "delivery charge refund";
        } else if (s.getQuote().getInsuredValue() > 0) {
            cap = s.getQuote().getInsuredValue();
            basis = "insured declared value";
        } else {
            cap = Math.min(s.getContents().getDeclaredValue(), s.getCarrier().getCatalog().getLiabilityCap());
            basis = "uninsured: min(declared value, " + s.getCarrier().getName() + " liability "
                    + Fmt.money(s.getCarrier().getCatalog().getLiabilityCap()) + ")";
        }
        // money already granted (or reserved by a pending claim) on this parcel uses up the same cap
        double used = 0;
        for (Claim other : DataStore.getInstance().getClaims()) {
            if (other != c && other.getShipment() == s && other.getStatus() != ClaimStatus.REJECTED
                    && (other.getType() == ClaimType.LATE) == (c.getType() == ClaimType.LATE)) {
                used += other.getApprovedAmount();
            }
        }
        double remaining = Math.max(0, cap - used);
        double payable = Fmt.round2(Math.min(c.getClaimedAmount(), remaining));
        c.setApprovedAmount(payable);
        if (payable <= 0) {
            c.addTrail("x Liability cap " + Fmt.money(cap) + " (" + basis + ")"
                    + (used > 0 ? ", already used " + Fmt.money(used) : "") + " -> nothing payable");
            c.reject("System");
            return true;
        }
        c.addTrail("v Liability cap " + Fmt.money(cap) + " (" + basis + ")"
                + (used > 0 ? ", already used " + Fmt.money(used) : "") + " -> payable " + Fmt.money(payable));
        return false;
    }
}
