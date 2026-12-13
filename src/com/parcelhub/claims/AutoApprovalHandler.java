package com.parcelhub.claims;

import com.parcelhub.core.Fmt;

/** PATTERN: Chain of Responsibility — ConcreteHandler: system auto-approves small claims. */
public class AutoApprovalHandler extends ClaimHandler {
    public static final double LIMIT = 500;

    @Override
    protected boolean process(Claim c) {
        if (c.getApprovedAmount() <= LIMIT) {
            c.approve("System (auto)");
            c.addTrail("v Auto-approved (payable <= " + Fmt.money(LIMIT) + ")");
            return true;
        }
        c.addTrail("> Above auto-approval limit " + Fmt.money(LIMIT) + ", passed on");
        return false;
    }
}
