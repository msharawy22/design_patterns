package com.parcelhub.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import static com.parcelhub.model.Permission.*;

/** The four user roles named in the project brief and what each is allowed to do. */
public enum Role {
    MERCHANT("Merchant", EnumSet.of(MANAGE_ADDRESSES, COMPARE_RATES, CREATE_SHIPMENT, CANCEL_SHIPMENT,
            VIEW_OWN_SHIPMENTS, REQUEST_PICKUP, START_RETURN, FILE_CLAIM, VIEW_REPORTS)),
    DISPATCH("Dispatch Staff", EnumSet.of(COMPARE_RATES, VIEW_ALL_SHIPMENTS, MANAGE_PICKUPS, SYNC_TRACKING,
            REVIEW_CLAIMS_SUPERVISOR, VIEW_REPORTS)),
    CUSTOMER("Customer", EnumSet.of(MANAGE_ADDRESSES, COMPARE_RATES, VIEW_OWN_SHIPMENTS, START_RETURN, FILE_CLAIM)),
    ADMIN("Administrator", EnumSet.allOf(Permission.class));

    private final String displayName;
    private final Set<Permission> permissions;

    Role(String displayName, Set<Permission> permissions) {
        this.displayName = displayName;
        this.permissions = Collections.unmodifiableSet(permissions);
    }

    public boolean has(Permission p) {
        return permissions.contains(p);
    }

    public Set<Permission> getPermissions() {
        return permissions;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
