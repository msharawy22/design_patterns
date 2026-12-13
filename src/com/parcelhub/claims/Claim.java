package com.parcelhub.claims;

import com.parcelhub.core.DataStore;
import com.parcelhub.model.Role;
import com.parcelhub.shipment.Shipment;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A compensation request for a damaged, lost or late shipment. */
public class Claim {
    private final String id;
    private final Shipment shipment;
    private final ClaimType type;
    private final double claimedAmount;
    private final String description;
    private final String filedBy;
    private final LocalDateTime filedAt;
    private double approvedAmount;
    private ClaimStatus status = ClaimStatus.SUBMITTED;
    private Role assignedRole;
    private String decidedBy;
    private final List<String> trail = new ArrayList<>();

    public Claim(String id, Shipment shipment, ClaimType type, double claimedAmount, String description, String filedBy) {
        this.id = id;
        this.shipment = shipment;
        this.type = type;
        this.claimedAmount = claimedAmount;
        this.approvedAmount = claimedAmount;
        this.description = description == null ? "" : description.trim();
        this.filedBy = filedBy;
        this.filedAt = DataStore.getInstance().now();
    }

    public void addTrail(String line) {
        trail.add(line);
    }

    public void approve(String by) {
        status = ClaimStatus.APPROVED;
        decidedBy = by;
        assignedRole = null;
    }

    public void reject(String by) {
        status = ClaimStatus.REJECTED;
        decidedBy = by;
        assignedRole = null;
        approvedAmount = 0;
    }

    public void escalateTo(Role role) {
        status = ClaimStatus.PENDING_REVIEW;
        assignedRole = role;
    }

    public String getId() { return id; }
    public Shipment getShipment() { return shipment; }
    public ClaimType getType() { return type; }
    public double getClaimedAmount() { return claimedAmount; }
    public double getApprovedAmount() { return approvedAmount; }
    public void setApprovedAmount(double v) { this.approvedAmount = v; }
    public String getDescription() { return description; }
    public String getFiledBy() { return filedBy; }
    public LocalDateTime getFiledAt() { return filedAt; }
    public ClaimStatus getStatus() { return status; }
    public Role getAssignedRole() { return assignedRole; }
    public String getDecidedBy() { return decidedBy; }
    public List<String> getTrail() { return Collections.unmodifiableList(trail); }
}
