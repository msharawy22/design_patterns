package com.parcelhub.claims;

import com.parcelhub.core.DataStore;
import com.parcelhub.core.Fmt;
import com.parcelhub.model.Role;
import com.parcelhub.model.User;

/** PATTERN: Chain of Responsibility — ConcreteHandler: dispatch supervisors review mid-size claims. */
public class SupervisorApprovalHandler extends ClaimHandler {
    public static final double LIMIT = 3000;

    @Override
    protected boolean process(Claim c) {
        if (c.getApprovedAmount() <= LIMIT) {
            c.escalateTo(Role.DISPATCH);
            c.addTrail("> Queued for dispatch supervisor review (<= " + Fmt.money(LIMIT) + ")");
            for (User u : DataStore.getInstance().getUsers()) {
                if (u.getRole() == Role.DISPATCH) u.notify("Claim " + c.getId() + " needs review", c.getType() + " " + Fmt.money(c.getApprovedAmount()));
            }
            return true;
        }
        c.addTrail("> Above supervisor limit " + Fmt.money(LIMIT) + ", passed on");
        return false;
    }
}
