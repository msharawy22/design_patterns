package com.parcelhub.returns;

/**
 * PATTERN: Chain of Responsibility (Behavioral) — Handler.
 * <p>
 * Return eligibility is a sequence of independent checks (delivered? duplicate? within the
 * window? returnable category? acceptable condition?) followed by an authorization step. Each
 * rule is one handler; a handler either stops the request with a rejection or passes it on.
 * Rules can be added, removed or re-ordered when building the chain without editing the others.
 */
public abstract class ReturnEligibilityHandler {
    private ReturnEligibilityHandler next;

    /** Links the next handler and returns it so chains can be written fluently. */
    public ReturnEligibilityHandler linkWith(ReturnEligibilityHandler next) {
        this.next = next;
        return next;
    }

    public final void handle(ReturnRequest request) {
        String rejection = check(request);
        if (rejection != null) {
            request.addTrail("x " + name() + ": " + rejection);
            request.reject();
            return;
        }
        request.addTrail("v " + name() + ": passed");
        if (next != null) {
            next.handle(request);
        }
    }

    protected abstract String name();

    /** @return null when the request passes this rule, otherwise the rejection reason. */
    protected abstract String check(ReturnRequest request);
}
