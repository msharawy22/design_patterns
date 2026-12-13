package com.parcelhub.claims;

import com.parcelhub.core.DataStore;
import com.parcelhub.core.Fmt;
import com.parcelhub.model.Role;
import com.parcelhub.model.User;

/** PATTERN: Chain of Responsibility — last ConcreteHandler: administrators review the largest claims. */
public class AdminApprovalHandler extends ClaimHandler {
    @Override
    protected boolean process(Claim c) {
        c.escalateTo(Role.ADMIN);
        c.addTrail("> Queued for administrator review");
        for (User u : DataStore.getInstance().getUsers()) {
            if (u.getRole() == Role.ADMIN) u.notify("High-value claim " + c.getId(), c.getType() + " " + Fmt.money(c.getApprovedAmount()));
        }
        return true;
    }
}
