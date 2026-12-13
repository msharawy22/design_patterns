package com.parcelhub.claims;

/**
 * PATTERN: Chain of Responsibility (Behavioral) — Handler (classic approval hierarchy).
 * <p>
 * A claim first passes validation and the liability cap, then travels up an approval ladder:
 * the system approves small amounts automatically, larger ones go to a dispatch supervisor,
 * the largest to an administrator. The sender (ClaimService) does not know who will finally
 * handle the claim, and approval limits can change by re-linking the chain.
 */
public abstract class ClaimHandler {
    private ClaimHandler next;

    public ClaimHandler setNext(ClaimHandler next) {
        this.next = next;
        return next;
    }

    public final void handle(Claim claim) {
        boolean handled = process(claim);
        if (!handled && next != null) {
            next.handle(claim);
        }
    }

    /** @return true if this handler finished the claim (approved, rejected or queued for review). */
    protected abstract boolean process(Claim claim);
}
