package com.parcelhub.returns;

import com.parcelhub.core.DataStore;
import com.parcelhub.shipment.Shipment;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A customer's or merchant's request to send delivered goods back. */
public class ReturnRequest {
    private final String id;
    private final Shipment original;
    private final ReturnReason reason;
    private final ItemCondition condition;
    private final String comment;
    private final String requestedBy;
    private final LocalDateTime requestedAt;
    private ReturnStatus status = ReturnStatus.REQUESTED;
    private final List<String> decisionTrail = new ArrayList<>();
    private Shipment returnShipment;
    private String paidBy = "-";
    private LocalDateTime completedAt;

    public ReturnRequest(String id, Shipment original, ReturnReason reason, ItemCondition condition, String comment, String requestedBy) {
        this.id = id;
        this.original = original;
        this.reason = reason;
        this.condition = condition;
        this.comment = comment == null ? "" : comment;
        this.requestedBy = requestedBy;
        this.requestedAt = DataStore.getInstance().now();
    }

    public void addTrail(String line) {
        decisionTrail.add(line);
    }

    public void approve(String paidBy) {
        this.status = ReturnStatus.APPROVED;
        this.paidBy = paidBy;
    }

    public void reject() {
        this.status = ReturnStatus.REJECTED;
    }

    /** Called by ReturnCompletionObserver when the return parcel is delivered to the merchant. */
    public void complete() {
        if (status == ReturnStatus.COMPLETED) return;
        status = ReturnStatus.COMPLETED;
        completedAt = DataStore.getInstance().now();
        if (original.getState().canStartReturn()) {
            original.markReturned();
        }
    }

    public double getReturnCost() {
        return returnShipment == null ? 0 : returnShipment.getShippingCost();
    }

    public String getId() { return id; }
    public Shipment getOriginal() { return original; }
    public ReturnReason getReason() { return reason; }
    public ItemCondition getCondition() { return condition; }
    public String getComment() { return comment; }
    public String getRequestedBy() { return requestedBy; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public ReturnStatus getStatus() { return status; }
    public List<String> getDecisionTrail() { return Collections.unmodifiableList(decisionTrail); }
    public Shipment getReturnShipment() { return returnShipment; }
    public void setReturnShipment(Shipment s) { this.returnShipment = s; }
    public String getPaidBy() { return paidBy; }
    public LocalDateTime getCompletedAt() { return completedAt; }
}
