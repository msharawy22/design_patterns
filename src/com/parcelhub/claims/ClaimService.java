package com.parcelhub.claims;

import com.parcelhub.core.DataStore;
import com.parcelhub.core.Fmt;
import com.parcelhub.model.Role;
import com.parcelhub.model.User;
import com.parcelhub.shipment.Shipment;

/** Builds the claim chain and records reviewer decisions. */
public class ClaimService {
    private final DataStore store = DataStore.getInstance();
    private final ClaimHandler chain;

    public ClaimService() {
        chain = new ClaimEligibilityHandler();
        chain.setNext(new LiabilityCapHandler())
                .setNext(new AutoApprovalHandler())
                .setNext(new SupervisorApprovalHandler())
                .setNext(new AdminApprovalHandler());
    }

    public Claim file(Shipment s, ClaimType type, double amount, String description, String actor) {
        Claim c = new Claim(store.nextId("CLM"), s, type, amount, description, actor);
        chain.handle(c);
        store.getClaims().add(0, c);
        notifyFiler(c);
        return c;
    }

    public void decide(Claim c, User reviewer, boolean approve, String note) {
        if (c.getStatus() != ClaimStatus.PENDING_REVIEW) {
            throw new IllegalStateException("Claim " + c.getId() + " is " + c.getStatus() + ", not pending review.");
        }
        if (reviewer.getRole() != Role.ADMIN && reviewer.getRole() != c.getAssignedRole()) {
            throw new IllegalStateException("Claim " + c.getId() + " is assigned to " + c.getAssignedRole() + ".");
        }
        String suffix = note == null || note.trim().isEmpty() ? "" : " - " + note.trim();
        if (approve) {
            c.approve(reviewer.getUsername());
            c.addTrail("v Approved by " + reviewer.getUsername() + suffix);
        } else {
            c.reject(reviewer.getUsername());
            c.addTrail("x Rejected by " + reviewer.getUsername() + suffix);
        }
        notifyFiler(c);
    }

    private void notifyFiler(Claim c) {
        User filer = store.findUser(c.getFiledBy());
        if (filer == null) return;
        if (c.getStatus() == ClaimStatus.APPROVED) {
            filer.notify("Claim " + c.getId() + " approved", Fmt.money(c.getApprovedAmount()) + " will be credited.");
        } else if (c.getStatus() == ClaimStatus.REJECTED) {
            filer.notify("Claim " + c.getId() + " rejected", c.getTrail().get(c.getTrail().size() - 1));
        } else {
            filer.notify("Claim " + c.getId() + " under review", "Assigned to " + c.getAssignedRole() + ".");
            // tell the reviewers that a claim is waiting for them
            for (User u : store.getUsers()) {
                if (u.isActive() && u.getRole() == c.getAssignedRole() && u != filer) {
                    u.notify("Claim " + c.getId() + " needs your review", c.getType() + " claim on " + c.getShipment().getId()
                            + ", payable " + Fmt.money(c.getApprovedAmount()) + ". Open Returns & claims to approve or reject.");
                }
            }
        }
    }
}
