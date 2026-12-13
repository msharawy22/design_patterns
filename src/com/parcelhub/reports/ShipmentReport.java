package com.parcelhub.reports;

import com.parcelhub.shipment.Shipment;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * PATTERN: Template Method (Behavioral) — AbstractClass.
 * <p>
 * Every report follows the same algorithm: choose the shipments in scope, group them, build one
 * row per group, then add summary lines. Only the scope rule, columns, row content and summary
 * differ. {@link #generate(List)} fixes the skeleton (it is final); subclasses fill in the steps.
 */
public abstract class ShipmentReport {

    public final ReportResult generate(List<Shipment> visibleShipments) {
        List<Shipment> scope = new ArrayList<>();
        for (Shipment s : visibleShipments) {
            if (include(s)) scope.add(s);
        }
        ReportResult result = new ReportResult(getTitle(), getColumns());
        for (Map.Entry<String, List<Shipment>> group : group(scope).entrySet()) {
            result.addRow(buildRow(group.getKey(), group.getValue()));
        }
        summarize(scope, result);
        return result;
    }

    /** Hook: which shipments count (default: all except cancelled). */
    protected boolean include(Shipment s) {
        return !s.getStateName().equals("Cancelled");
    }

    /** Hook: default grouping is by courier. */
    protected Map<String, List<Shipment>> group(List<Shipment> scope) {
        Map<String, List<Shipment>> groups = new TreeMap<>();
        for (Shipment s : scope) {
            groups.computeIfAbsent(s.getCarrier().getName(), k -> new ArrayList<>()).add(s);
        }
        return groups;
    }

    public abstract String getTitle();

    protected abstract String[] getColumns();

    protected abstract Object[] buildRow(String groupName, List<Shipment> shipments);

    protected abstract void summarize(List<Shipment> scope, ReportResult result);

    protected static String pct(int part, int whole) {
        return whole == 0 ? "-" : Math.round(100.0 * part / whole) + "%";
    }
}
