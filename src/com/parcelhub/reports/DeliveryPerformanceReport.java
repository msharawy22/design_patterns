package com.parcelhub.reports;

import com.parcelhub.shipment.Shipment;
import com.parcelhub.tracking.TrackingEvent;
import com.parcelhub.tracking.TrackingEventType;

import java.util.List;
import java.util.Locale;

/** PATTERN: Template Method — ConcreteClass: on-time performance per courier. */
public class DeliveryPerformanceReport extends ShipmentReport {

    @Override
    public String getTitle() {
        return "Delivery performance by courier";
    }

    /** Only outbound shipments that were handed to a courier. */
    @Override
    protected boolean include(Shipment s) {
        return super.include(s) && !s.isReturnShipment() && s.getLabelCreatedAt() != null;
    }

    @Override
    protected String[] getColumns() {
        return new String[]{"Courier", "Shipped", "Delivered", "On time", "Late", "With exceptions", "Open problems", "On-time rate", "Avg transit (days)"};
    }

    @Override
    protected Object[] buildRow(String carrier, List<Shipment> list) {
        int delivered = 0, onTime = 0, late = 0, exceptions = 0, open = 0;
        double transit = 0;
        for (Shipment s : list) {
            if (s.isDelivered()) {
                delivered++;
                transit += s.getTransitDays();
                if (s.isLate()) late++;
                else onTime++;
            }
            if (hadException(s)) exceptions++;
            if (s.getStateName().equals("Exception")) open++;
        }
        return new Object[]{carrier, list.size(), delivered, onTime, late, exceptions, open, pct(onTime, delivered),
                delivered == 0 ? "-" : String.format(Locale.ENGLISH, "%.1f", transit / delivered)};
    }

    @Override
    protected void summarize(List<Shipment> scope, ReportResult r) {
        int delivered = 0, onTime = 0, inFlight = 0;
        for (Shipment s : scope) {
            if (s.isDelivered()) {
                delivered++;
                if (!s.isLate()) onTime++;
            } else if (!s.getState().isTerminal()) {
                inFlight++;
            }
        }
        r.addSummary("Network on-time rate: " + pct(onTime, delivered) + " of " + delivered + " delivered shipments");
        r.addSummary(inFlight + " shipment(s) still in progress");
    }

    private boolean hadException(Shipment s) {
        for (TrackingEvent e : s.getEvents()) {
            if (e.getType() == TrackingEventType.EXCEPTION) return true;
        }
        return false;
    }
}
