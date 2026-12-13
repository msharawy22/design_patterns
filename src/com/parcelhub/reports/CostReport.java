package com.parcelhub.reports;

import com.parcelhub.claims.Claim;
import com.parcelhub.claims.ClaimStatus;
import com.parcelhub.core.DataStore;
import com.parcelhub.core.Fmt;
import com.parcelhub.returns.ReturnRequest;
import com.parcelhub.shipment.Shipment;

import java.util.List;

/** PATTERN: Template Method — ConcreteClass: shipping spend per courier. */
public class CostReport extends ShipmentReport {

    @Override
    public String getTitle() {
        return "Shipping cost summary by courier";
    }

    @Override
    protected String[] getColumns() {
        return new String[]{"Courier", "Outbound", "Outbound cost", "Add-on options", "Return postage", "Claims credited", "Net cost", "Avg / outbound"};
    }

    @Override
    protected Object[] buildRow(String carrier, List<Shipment> list) {
        int outbound = 0;
        double outCost = 0, options = 0, returnCost = 0, credits = 0;
        for (Shipment s : list) {
            if (s.isReturnShipment()) {
                returnCost += merchantPaidPostage(s);
            } else {
                outbound++;
                outCost += s.getShippingCost();
                options += s.getShippingCost() - s.getQuote().getBaseCost();
            }
            credits += approvedClaims(s);
        }
        return new Object[]{carrier, outbound, Fmt.money(outCost), Fmt.money(options), Fmt.money(returnCost),
                Fmt.money(credits), Fmt.money(outCost + returnCost - credits), Fmt.money(outbound == 0 ? 0 : outCost / outbound)};
    }

    @Override
    protected void summarize(List<Shipment> scope, ReportResult r) {
        double total = 0, credits = 0;
        Shipment priciest = null;
        for (Shipment s : scope) {
            total += s.isReturnShipment() ? merchantPaidPostage(s) : s.getShippingCost();
            credits += approvedClaims(s);
            if (!s.isReturnShipment() && (priciest == null || s.getShippingCost() > priciest.getShippingCost())) priciest = s;
        }
        r.addSummary("Total postage: " + Fmt.money(total) + "; claim credits: " + Fmt.money(credits) + "; net: " + Fmt.money(total - credits));
        if (priciest != null) {
            r.addSummary("Most expensive shipment: " + priciest.getId() + " (" + priciest.getQuote().getDescription() + ", "
                    + Fmt.money(priciest.getShippingCost()) + ")");
        }
    }

    /** Return postage is the merchant's cost only when the merchant pays it (customer-paid returns are excluded). */
    private double merchantPaidPostage(Shipment returnShipment) {
        for (ReturnRequest r : DataStore.getInstance().getReturns()) {
            if (r.getReturnShipment() == returnShipment) {
                return "Customer".equalsIgnoreCase(r.getPaidBy()) ? 0 : returnShipment.getShippingCost();
            }
        }
        return returnShipment.getShippingCost();
    }

    private double approvedClaims(Shipment s) {
        double sum = 0;
        for (Claim c : DataStore.getInstance().getClaims()) {
            if (c.getShipment() == s && c.getStatus() == ClaimStatus.APPROVED) sum += c.getApprovedAmount();
        }
        return sum;
    }
}
