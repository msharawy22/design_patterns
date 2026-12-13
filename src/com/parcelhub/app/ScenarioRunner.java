package com.parcelhub.app;

import com.parcelhub.carrier.Carrier;
import com.parcelhub.carrier.SimulationProfile;
import com.parcelhub.claims.Claim;
import com.parcelhub.claims.ClaimType;
import com.parcelhub.core.DataStore;
import com.parcelhub.core.Fmt;
import com.parcelhub.label.Label;
import com.parcelhub.label.PlainTextLabelRenderer;
import com.parcelhub.label.ShippingLabel;
import com.parcelhub.label.ZplLabelRenderer;
import com.parcelhub.model.Address;
import com.parcelhub.model.User;
import com.parcelhub.notify.Notification;
import com.parcelhub.pickup.Pickup;
import com.parcelhub.pickup.PickupService;
import com.parcelhub.pickup.PickupSlot;
import com.parcelhub.platform.AccessDeniedException;
import com.parcelhub.platform.AuthService;
import com.parcelhub.platform.DemoDataSeeder;
import com.parcelhub.platform.SecuredShippingPlatformProxy;
import com.parcelhub.platform.ShippingPlatform;
import com.parcelhub.quote.BestValueStrategy;
import com.parcelhub.quote.CheapestFirstStrategy;
import com.parcelhub.quote.FastestFirstStrategy;
import com.parcelhub.quote.OptionalServices;
import com.parcelhub.quote.Quote;
import com.parcelhub.quote.QuoteSelectionStrategy;
import com.parcelhub.quote.ShippingRequest;
import com.parcelhub.reports.ReportType;
import com.parcelhub.returns.ItemCondition;
import com.parcelhub.returns.ReturnReason;
import com.parcelhub.returns.ReturnRequest;
import com.parcelhub.shipment.Parcel;
import com.parcelhub.shipment.ParcelBundle;
import com.parcelhub.shipment.ParcelCategory;
import com.parcelhub.shipment.Shipment;
import com.parcelhub.shipment.ShipmentBuilder;
import com.parcelhub.shipment.state.IllegalTransitionException;
import com.parcelhub.tracking.TrackingEvent;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Runnable console scenarios: one per design pattern, each exercising the real classes
 * through the same entry points the GUI uses. Run with:  java -cp out com.parcelhub.app.ScenarioRunner
 */
public class ScenarioRunner {
    private static final DataStore STORE = DataStore.getInstance();
    private static int failures = 0;

    public static void main(String[] args) {
        DemoDataSeeder.seedIfEmpty();
        AuthService auth = new AuthService();
        ShippingPlatform merchant = new SecuredShippingPlatformProxy(auth.login("merchant", "merchant123"));
        ShippingPlatform dispatch = new SecuredShippingPlatformProxy(auth.login("dispatch", "dispatch123"));
        ShippingPlatform customer = new SecuredShippingPlatformProxy(auth.login("customer", "customer123"));
        ShippingPlatform admin = new SecuredShippingPlatformProxy(auth.login("admin", "admin1234"));

        Address warehouse = find(merchant, "Main warehouse");
        Address laila = find(merchant, "Laila Mostafa");
        Address omar = find(merchant, "Omar Khaled");

        // ------------------------------------------------------------------ 1 Singleton
        header(1, "Singleton", "DataStore");
        DataStore a = DataStore.getInstance();
        DataStore b = DataStore.getInstance();
        println("Two getInstance() calls return the same object: " + (a == b));
        println("Shared data: " + a.getUsers().size() + " users, " + a.getShipments().size() + " shipments, "
                + a.getCarriers().size() + " couriers; simulated clock " + Fmt.dateTime(a.now()));
        check(a == b, "singleton identity");

        // ------------------------------------------------------------------ 2 Factory Method
        header(2, "Factory Method", "User.createNotificationChannel()");
        for (User u : STORE.getUsers()) {
            println(String.format("%-10s %-15s -> %s", u.getUsername(), u.getRole(), u.getPreferredChannelName()));
        }
        int before = STORE.getNotifications().size();
        STORE.findUser("customer").notify("Test", "Factory method demo");
        Notification n = STORE.getNotifications().get(0);
        println("customer.notify(...) delivered via " + n.getChannel() + " to " + n.getContact());
        check(STORE.getNotifications().size() == before + 1 && n.getChannel().equals("SMS"), "customer uses SMS");

        // ------------------------------------------------------------------ 3 Abstract Factory
        header(3, "Abstract Factory", "CarrierFactory -> FastEx / SwiftPost / EcoShip families");
        for (Carrier c : merchant.getCarriers()) {
            println(String.format("%-10s catalog=%-16s pricing=%-24s tracking=%-26s label=%s", c.getName(),
                    c.getCatalog().getClass().getSimpleName(), c.getRateCalculator().getClass().getSimpleName(),
                    c.getTrackingFeed().getClass().getSimpleName(), c.createDefaultLabelRenderer().getFormatName()));
        }
        check(merchant.getCarriers().size() == 3, "three courier families");

        // ------------------------------------------------------------------ 4 Strategy + Decorator
        ShippingRequest req = new ShippingRequest("Cairo", "Alexandria", 2.5, 40 * 30 * 20, 3000, null,
                new OptionalServices(true, true, false, false));
        header(4, "Strategy", "QuoteSelectionStrategy (cheapest / fastest / best value)");
        for (QuoteSelectionStrategy st : Arrays.asList(new CheapestFirstStrategy(), new FastestFirstStrategy(), new BestValueStrategy())) {
            List<Quote> ranked = merchant.compareRates(req, st);
            println(String.format("%-28s -> top: %-34s %s, %d day(s)", st.getName(), ranked.get(0).getDescription(),
                    Fmt.money(ranked.get(0).getCost()), ranked.get(0).getEstimatedDays()));
        }
        header(5, "Decorator", "Insurance + Signature wrapped around a base quote");
        Quote q = merchant.compareRates(req, new CheapestFirstStrategy()).get(0);
        for (String line : q.getBreakdown()) println("  " + line);
        println("  = " + Fmt.money(q.getCost()) + "   (" + q.getClass().getSimpleName() + " wrapping ...)");
        check(q.getCost() > q.getBaseCost() && q.getInsuredValue() == 3000, "decorators add fees and insurance");

        // ------------------------------------------------------------------ 6 Composite + 7 Builder
        header(6, "Composite", "ParcelBundle of Parcels / Bundles");
        ParcelBundle order = new ParcelBundle("Order NG-2000");
        ParcelBundle accessories = new ParcelBundle("Accessories bag");
        accessories.add(new Parcel("Charger", ParcelCategory.ELECTRONICS, 12, 10, 5, 0.3, 300))
                .add(new Parcel("Cable set", ParcelCategory.ELECTRONICS, 15, 10, 4, 0.2, 150));
        order.add(new Parcel("Laptop", ParcelCategory.ELECTRONICS, 40, 30, 6, 2.1, 18000)).add(accessories);
        println(order + " -> declared " + Fmt.money(order.getDeclaredValue()) + ", volume " + (int) order.getVolumeCm3() + " cm3");
        check(order.countParcels() == 3, "bundle counts nested parcels");

        header(7, "Builder", "ShipmentBuilder");
        ShipmentBuilder bad = new ShipmentBuilder("merchant").from(warehouse);
        println("Incomplete builder errors: " + bad.validate());
        ShippingRequest bundleReq = ShippingRequest.forItem("Cairo", "Alexandria", order, null, OptionalServices.none());
        Quote fastQuote = merchant.compareRates(bundleReq, new FastestFirstStrategy()).get(0);
        Shipment built = merchant.createShipment(new ShipmentBuilder("merchant").from(warehouse).to(laila)
                .addItem(order).withQuote(fastQuote).reference("NG-2000").instructions("Call before delivery"));
        println("Built " + built + " with " + built.getQuote().getDescription());
        check(built.getStateName().equals("Created"), "builder creates a Created shipment");

        // ------------------------------------------------------------------ 8 State
        header(8, "State", "Shipment lifecycle");
        try {
            built.schedulePickup("PU-X");
        } catch (IllegalTransitionException ex) {
            println("Created -> schedulePickup rejected: " + ex.getMessage());
        }
        built.setSimulationProfile(SimulationProfile.ON_TIME);
        merchant.generateLabel(built);
        println("After label: " + built.getStateName() + "; allowed actions " + built.getState().getAllowedActions());
        check(built.getStateName().equals("Label created"), "label moves to Label created");

        // ------------------------------------------------------------------ 9 Bridge
        header(9, "Bridge", "Label abstraction x LabelRenderer implementation");
        Label text = new ShippingLabel(built, new PlainTextLabelRenderer());
        println(text.render());
        text.setRenderer(new ZplLabelRenderer());
        String zpl = text.render();
        println("Same label rendered as ZPL (first lines): " + zpl.substring(0, zpl.indexOf("^FS") + 3).replace('\n', ' '));
        check(zpl.startsWith("^XA"), "ZPL renderer");

        // ------------------------------------------------------------------ 10 Command
        header(10, "Command", "Pickup commands with audit + undo");
        LocalDate day = PickupService.nextWorkingDay(STORE.now().toLocalDate().plusDays(1));
        Pickup pickup = merchant.requestPickup(Collections.singletonList(built), day, PickupSlot.MORNING);
        dispatch.confirmPickup(pickup);
        dispatch.reschedulePickup(pickup, day, PickupSlot.EVENING);
        println("Pickup " + pickup.getId() + " now " + pickup.getStatus() + " " + pickup.getSlot());
        println("Undo -> " + dispatch.undoLastDispatchAction() + "   => slot " + pickup.getSlot());
        for (int i = 0; i < 3; i++) println("  audit: " + dispatch.getAuditLog().get(i).getAction() + " [" + dispatch.getAuditLog().get(i).getResult() + "]");
        check(pickup.getSlot() == PickupSlot.MORNING, "undo restored slot");

        // ------------------------------------------------------------------ 11 Adapter + Observer
        header(11, "Adapter", "Vendor CSV / XML / JSON scans -> TrackingEvent");
        List<TrackingEvent> imported = dispatch.syncTracking(built, true);
        TrackingEvent first = imported.get(0);
        println(built.getCarrier().getName() + " feed (" + built.getCarrier().getTrackingFeed().getVendorFormat() + ")");
        println("raw code '" + first.getRawCode() + "' adapted to " + first.getType() + " from " + first.getSource());
        check(built.getStateName().equals("In transit"), "PICKED_UP moved shipment to In transit");

        header(12, "Observer", "CustomerNotifier / MerchantNotifier / ExceptionMonitor");
        int notesBefore = STORE.getNotifications().size();
        dispatch.syncTrackingToEnd(built);
        println("Observers on shipment: " + built.getObservers().size() + "; new notifications: "
                + (STORE.getNotifications().size() - notesBefore));
        for (int i = 2; i >= 0; i--) {
            Notification x = STORE.getNotifications().get(i);
            println("  " + x.getChannel() + " -> " + x.getRecipientName() + ": " + x.getSubject());
        }
        check(built.isDelivered(), "delivered");

        // ------------------------------------------------------------------ 13 Prototype
        header(13, "Prototype", "Repeat shipment / template registry / return copy");
        Shipment again = merchant.repeatShipment(built);
        println("Copy " + again.getId() + " (" + again.getStateName() + ") of " + built.getId()
                + "; same parcels? " + (again.getContents() == built.getContents()) + " (deep copy); parcels "
                + again.getContents().countParcels());
        Shipment fromTemplate = merchant.createFromTemplate("Weekly restock - Alex showroom");
        println("From template: " + fromTemplate.getId() + " to " + fromTemplate.getRecipient().getLabel());
        check(again.getContents() != built.getContents() && again.getContents().countParcels() == 3, "deep copy");

        // ------------------------------------------------------------------ 14 Chain of Responsibility (returns)
        header(14, "Chain of Responsibility", "Return eligibility chain + claim approval chain");
        Shipment omarDelivered = null;
        for (Shipment s : customer.getShipments()) {
            if (s.getStateName().equals("Delivered") && "NG-1040".equals(s.getReference())) omarDelivered = s;
        }
        ReturnRequest r1 = customer.startReturn(omarDelivered, ReturnReason.CHANGED_MIND, ItemCondition.OPENED, "");
        println("Return " + r1.getId() + " -> " + r1.getStatus());
        for (String t : r1.getDecisionTrail()) println("    " + t);
        ReturnRequest r2 = customer.startReturn(omarDelivered, ReturnReason.NOT_AS_DESCRIBED, ItemCondition.OPENED, "Charger is 10W not 20W");
        println("Return " + r2.getId() + " -> " + r2.getStatus() + ", return shipment " + r2.getReturnShipment().getTrackingNumber()
                + " paid by " + r2.getPaidBy());
        Claim small = merchant.fileClaim(built, ClaimType.DAMAGED, 450, "Laptop screen cracked in transit");
        Claim rejected = merchant.fileClaim(built, ClaimType.LATE, 50, "Requesting a refund for delay");
        println("Claim " + small.getId() + " " + small.getStatus() + " | " + String.join(" | ", small.getTrail()));
        println("Claim " + rejected.getId() + " " + rejected.getStatus() + " | " + rejected.getTrail().get(0));
        check(r2.getReturnShipment() != null && small.getStatus().toString().equals("Approved")
                && rejected.getStatus().toString().equals("Rejected"), "return approved, small claim auto-approved, on-time LATE claim rejected");

        // ------------------------------------------------------------------ 15 Proxy
        header(15, "Proxy", "SecuredShippingPlatformProxy");
        try {
            customer.createShipment(new ShipmentBuilder("customer"));
        } catch (AccessDeniedException ex) {
            println("customer.createShipment -> DENIED: " + ex.getMessage());
        }
        try {
            merchant.confirmPickup(pickup);
        } catch (AccessDeniedException ex) {
            println("merchant.confirmPickup -> DENIED: " + ex.getMessage());
        }
        println("Shipments visible: merchant=" + merchant.getShipments().size() + ", customer=" + customer.getShipments().size()
                + ", dispatch=" + dispatch.getShipments().size());
        check(customer.getShipments().size() < dispatch.getShipments().size(), "proxy filters data");

        // ------------------------------------------------------------------ 16 Facade
        header(16, "Facade", "ShippingPlatformFacade");
        println("The GUI and this runner call only ShippingPlatform methods; e.g. startReturn() above ran the chain, "
                + "cloned a Prototype, attached Observers and registered the courier Adapter in one call.");

        // ------------------------------------------------------------------ 17 Template Method
        header(17, "Template Method", "ShipmentReport.generate()");
        for (ReportType t : ReportType.values()) {
            println(admin.generateReport(t, admin.getShipments()).toText());
        }

        // ------------------------------------------------------------------ pending claims review
        for (Claim c : admin.getClaims()) {
            if (c.getStatus().toString().equals("Pending review")) {
                println("Pending claim " + c.getId() + " " + c.getType() + " " + Fmt.money(c.getApprovedAmount()) + " -> " + c.getAssignedRole());
            }
        }

        println("\n" + (failures == 0 ? "ALL SCENARIO CHECKS PASSED" : failures + " CHECK(S) FAILED"));
        if (failures > 0) System.exit(1);
    }

    private static Address find(ShippingPlatform api, String label) {
        for (Address a : api.getAddressBook()) if (a.getLabel().equals(label)) return a;
        throw new IllegalStateException("address " + label);
    }

    private static void header(int n, String pattern, String where) {
        System.out.println();
        System.out.println("=== Scenario " + n + ": " + pattern + "  (" + where + ")");
    }

    private static void println(String s) {
        System.out.println(s);
    }

    private static void check(boolean ok, String what) {
        System.out.println(ok ? "   [OK] " + what : "   [FAIL] " + what);
        if (!ok) failures++;
    }
}
