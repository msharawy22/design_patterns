package com.parcelhub.reports;

import com.parcelhub.claims.Claim;
import com.parcelhub.claims.ClaimStatus;
import com.parcelhub.core.DataStore;
import com.parcelhub.core.Fmt;
import com.parcelhub.returns.ReturnRequest;
import com.parcelhub.returns.ReturnStatus;
import com.parcelhub.shipment.Shipment;

import java.util.List;

/** PATTERN: Template Method — ConcreteClass: returns and claims outcomes per courier. */
public class ReturnsClaimsReport extends ShipmentReport {

    @Override
    public String getTitle() {
        return "Returns & claims by courier";
    }

    @Override
    protected boolean include(Shipment s) {
        return !s.isReturnShipment();
    }

    @Override
    protected String[] getColumns() {
        return new String[]{"Courier", "Returns requested", "Approved", "Rejected", "Completed", "Claims", "Claims approved",
                "Claims pending", "Amount claimed", "Amount credited"};
    }

    @Override
    protected Object[] buildRow(String carrier, List<Shipment> list) {
        int req = 0, appr = 0, rej = 0, done = 0, claims = 0, cAppr = 0, cPend = 0;
        double claimed = 0, credited = 0;
        DataStore store = DataStore.getInstance();
        for (ReturnRequest r : store.getReturns()) {
            if (!list.contains(r.getOriginal())) continue;
            req++;
            if (r.getStatus() == ReturnStatus.APPROVED) appr++;
            if (r.getStatus() == ReturnStatus.COMPLETED) { appr++; done++; }
            if (r.getStatus() == ReturnStatus.REJECTED) rej++;
        }
        for (Claim c : store.getClaims()) {
            if (!list.contains(claimSubject(c))) continue;
            claims++;
            claimed += c.getClaimedAmount();
            if (c.getStatus() == ClaimStatus.APPROVED) { cAppr++; credited += c.getApprovedAmount(); }
            if (c.getStatus() == ClaimStatus.PENDING_REVIEW) cPend++;
        }
        return new Object[]{carrier, req, appr, rej, done, claims, cAppr, cPend, Fmt.money(claimed), Fmt.money(credited)};
    }

    /** Claims filed on a return shipment are counted against the original (outbound) shipment. */
    private static Shipment claimSubject(Claim c) {
        Shipment s = c.getShipment();
        if (!s.isReturnShipment()) return s;
        for (ReturnRequest r : DataStore.getInstance().getReturns()) {
            if (r.getReturnShipment() == s) return r.getOriginal();
        }
        return s;
    }

    @Override
    protected void summarize(List<Shipment> scope, ReportResult r) {
        int delivered = 0, returned = 0;
        for (Shipment s : scope) {
            if (s.isDelivered()) delivered++;
            if (s.getStateName().equals("Returned")) returned++;
        }
        r.addSummary("Return rate: " + pct(returned, delivered) + " of delivered shipments came back");
        int pending = 0;
        for (Claim c : DataStore.getInstance().getClaims()) {
            if (scope.contains(claimSubject(c)) && c.getStatus() == ClaimStatus.PENDING_REVIEW) pending++;
        }
        r.addSummary(pending + " claim(s) waiting for a reviewer");
    }
}
