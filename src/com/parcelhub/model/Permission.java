package com.parcelhub.model;

/** Fine-grained operations checked by the protection proxy. */
public enum Permission {
    MANAGE_ADDRESSES,
    COMPARE_RATES,
    CREATE_SHIPMENT,
    CANCEL_SHIPMENT,
    VIEW_OWN_SHIPMENTS,
    VIEW_ALL_SHIPMENTS,
    REQUEST_PICKUP,
    MANAGE_PICKUPS,
    SYNC_TRACKING,
    START_RETURN,
    FILE_CLAIM,
    REVIEW_CLAIMS_SUPERVISOR,
    REVIEW_CLAIMS_ADMIN,
    VIEW_REPORTS,
    MANAGE_USERS
}
