package com.parcelhub.platform;

import com.parcelhub.carrier.Carrier;
import com.parcelhub.carrier.SimulationProfile;
import com.parcelhub.carrier.ecoship.EcoShipFactory;
import com.parcelhub.carrier.fastex.FastExFactory;
import com.parcelhub.carrier.swiftpost.SwiftPostFactory;
import com.parcelhub.claims.ClaimType;
import com.parcelhub.core.DataStore;
import com.parcelhub.model.Address;
import com.parcelhub.model.Role;
import com.parcelhub.model.User;
import com.parcelhub.pickup.Pickup;
import com.parcelhub.pickup.PickupService;
import com.parcelhub.pickup.PickupSlot;
import com.parcelhub.quote.OptionalServices;
import com.parcelhub.quote.Quote;
import com.parcelhub.quote.RateComparisonService;
import com.parcelhub.quote.ShippingRequest;
import com.parcelhub.returns.ItemCondition;
import com.parcelhub.returns.ReturnReason;
import com.parcelhub.returns.ReturnRequest;
import com.parcelhub.shipment.Parcel;
import com.parcelhub.shipment.ParcelCategory;
import com.parcelhub.shipment.Shipment;
import com.parcelhub.shipment.ShipmentBuilder;
import com.parcelhub.shipment.ShipmentItem;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Builds a realistic simulated history (Nov-Dec 2026) by driving the REAL workflows through
 * the facade: quotes, builder, labels, pickups (commands), courier scans (adapters + state +
 * observers), returns and claims (chains). Nothing is inserted "behind the back" of the design.
 */
public final class DemoDataSeeder {
    private final DataStore store = DataStore.getInstance();
    private ShippingPlatformFacade merchantApi;
    private ShippingPlatformFacade merchant2Api;
    private ShippingPlatformFacade dispatchApi;
    private ShippingPlatformFacade customerApi;
    private ShippingPlatformFacade customer2Api;
    private ShippingPlatformFacade adminApi;

    private Address warehouse, alexShowroom, omarHome, lailaHome, hassan, nour, ahmed, tamer, workshop, lailaFromCotton;

    public static void seedIfEmpty() {
        if (DataStore.getInstance().getUsers().isEmpty()) {
            new DemoDataSeeder().seed();
        }
    }

    public static void seedCarriersAndUsersOnly() {
        DemoDataSeeder s = new DemoDataSeeder();
        s.carriers();
        s.users();
        s.addresses();
    }

    private void seed() {
        carriers();
        users();
        addresses();
        history();
        store.setNow(LocalDateTime.of(2026, 12, 11, 9, 0));
        currentWork();
        store.getAuditLog().clear();
        store.audit("system", "Demo data loaded (simulated clock: 11 Dec 2026 09:00)", "OK");
    }

    private void carriers() {
        store.getCarriers().add(new Carrier(new FastExFactory()));
        store.getCarriers().add(new Carrier(new SwiftPostFactory()));
        store.getCarriers().add(new Carrier(new EcoShipFactory()));
    }

    private void users() {
        AuthService auth = new AuthService();
        User admin = auth.createUser(Role.ADMIN, "admin", "admin1234", "Mona Adel", "mona.adel@parcelhub.eg", "01000000001", null);
        User dispatch = auth.createUser(Role.DISPATCH, "dispatch", "dispatch123", "Karim Fathy", "karim.fathy@parcelhub.eg", "01000000002", null);
        User merchant = auth.createUser(Role.MERCHANT, "merchant", "merchant123", "Youssef Nabil", "orders@nilegadgets.eg", "01011112222", "Nile Gadgets");
        User merchant2 = auth.createUser(Role.MERCHANT, "merchant2", "merchant456", "Salma Hany", "hello@cottonco.eg", "01133334444", "Cotton & Co.");
        User customer = auth.createUser(Role.CUSTOMER, "customer", "customer123", "Omar Khaled", "omar.khaled@mail.com", "01012345678", null);
        User customer2 = auth.createUser(Role.CUSTOMER, "customer2", "customer456", "Laila Mostafa", "laila.m@mail.com", "01298765432", null);
        adminApi = new ShippingPlatformFacade(admin);
        dispatchApi = new ShippingPlatformFacade(dispatch);
        merchantApi = new ShippingPlatformFacade(merchant);
        merchant2Api = new ShippingPlatformFacade(merchant2);
        customerApi = new ShippingPlatformFacade(customer);
        customer2Api = new ShippingPlatformFacade(customer2);
    }

    private Address addr(ShippingPlatformFacade api, String label, String name, String phone, String email,
                         String street, String city, String zip, boolean def) {
        return api.saveAddress(new Address(null, null, label, name, phone, email, street, city, zip, def));
    }

    private void addresses() {
        warehouse = addr(merchantApi, "Main warehouse", "Nile Gadgets Warehouse", "01011112222", "orders@nilegadgets.eg",
                "14 Industrial Zone, El Obour", "Cairo", "11828", true);
        alexShowroom = addr(merchantApi, "Alex showroom", "Nile Gadgets Showroom", "01011113333", "alex@nilegadgets.eg",
                "22 Fouad St", "Alexandria", "21511", false);
        omarHome = addr(merchantApi, "Omar Khaled", "Omar Khaled", "01012345678", "omar.khaled@mail.com",
                "5 Haram St, Apt 12", "Giza", "12556", false);
        lailaHome = addr(merchantApi, "Laila Mostafa", "Laila Mostafa", "01298765432", "laila.m@mail.com",
                "40 Corniche Rd, Stanley", "Alexandria", "21523", false);
        hassan = addr(merchantApi, "Hassan Ali", "Hassan Ali", "01055556666", "hassan.ali@mail.com",
                "3 Kornish El Nile", "Aswan", "81511", false);
        nour = addr(merchantApi, "Nour Samir", "Nour Samir", "01277778888", "nour.samir@mail.com",
                "17 Gomhoria St", "Mansoura", "35511", false);
        ahmed = addr(merchantApi, "Ahmed Fawzy", "Ahmed Fawzy", "01599990000", "ahmed.fawzy@mail.com",
                "Sheraton Rd, Villa 8", "Hurghada", "84511", false);
        tamer = addr(merchantApi, "Tamer Said", "Tamer Said", "01022223333", "tamer.said@mail.com",
                "9 El Gomhoreya St", "Port Said", "42511", false);
        workshop = addr(merchant2Api, "Workshop", "Cotton & Co. Workshop", "01133334444", "hello@cottonco.eg",
                "8 El Galaa St", "Mansoura", "35512", true);
        lailaFromCotton = addr(merchant2Api, "Laila Mostafa", "Laila Mostafa", "01298765432", "laila.m@mail.com",
                "40 Corniche Rd, Stanley", "Alexandria", "21523", false);
        addr(customerApi, "Home", "Omar Khaled", "01012345678", "omar.khaled@mail.com", "5 Haram St, Apt 12", "Giza", "12556", true);
        addr(customerApi, "Office", "Omar Khaled", "01012345678", "omar.khaled@mail.com", "90 Tahrir St, Dokki", "Giza", "12611", false);
        addr(customer2Api, "Home", "Laila Mostafa", "01298765432", "laila.m@mail.com", "40 Corniche Rd, Stanley", "Alexandria", "21523", true);
    }

    // ----------------------------------------------------------------------------------- helpers
    private Shipment ship(ShippingPlatformFacade api, Address from, Address to, String carrierName, String serviceCode,
                          OptionalServices options, SimulationProfile profile, String ref, ShipmentItem... items) {
        Carrier carrier = store.findCarrier(carrierName);
        ShipmentBuilder b = new ShipmentBuilder(api.getCurrentUser().getUsername()).from(from).to(to)
                .reference(ref).simulationProfile(profile).consolidateAs("Order " + ref);
        for (ShipmentItem i : items) b.addItem(i);
        ShippingRequest req = ShippingRequest.forItem(from.getCity(), to.getCity(), b.buildContents(), null, options);
        Quote q = new RateComparisonService(store.getCarriers()).quoteFor(carrier, carrier.findService(serviceCode), req);
        b.withQuote(q);
        Shipment s = api.createShipment(b);
        api.generateLabel(s);
        return s;
    }

    /** Book and confirm one pickup per courier/sender for the given shipments, then optionally run their journeys. */
    private void collectAndDeliver(ShippingPlatformFacade owner, List<Shipment> shipments, boolean runToEnd) {
        List<List<Shipment>> groups = new ArrayList<>();
        for (Shipment s : shipments) {
            List<Shipment> target = null;
            for (List<Shipment> g : groups) {
                if (g.get(0).getCarrier() == s.getCarrier() && g.get(0).getSender().getId().equals(s.getSender().getId())) target = g;
            }
            if (target == null) {
                target = new ArrayList<>();
                groups.add(target);
            }
            target.add(s);
        }
        for (List<Shipment> g : groups) {
            Pickup p = owner.requestPickup(g, PickupService.nextWorkingDay(store.now().toLocalDate().plusDays(1)), PickupSlot.MORNING);
            dispatchApi.confirmPickup(p);
            if (runToEnd) {
                for (Shipment s : g) dispatchApi.syncTrackingToEnd(s);
            }
        }
    }

    private static Parcel parcel(String what, ParcelCategory cat, double l, double w, double h, double kg, double value) {
        return new Parcel(what, cat, l, w, h, kg, value);
    }

    // ----------------------------------------------------------------------------------- history
    private void history() {
        OptionalServices none = OptionalServices.none();
        OptionalServices insured = new OptionalServices(true, false, false, false);
        OptionalServices signed = new OptionalServices(false, true, false, false);

        store.setNow(LocalDateTime.of(2026, 11, 16, 10, 0));
        Shipment a1 = ship(merchantApi, warehouse, lailaHome, "FastEx", "FX-EX", insured, SimulationProfile.ON_TIME, "NG-1001",
                parcel("Wireless headphones", ParcelCategory.ELECTRONICS, 25, 20, 10, 0.9, 2400));
        Shipment a2 = ship(merchantApi, warehouse, hassan, "SwiftPost", "SP-ST", none, SimulationProfile.LATE, "NG-1002",
                parcel("Laptop sleeve and mouse", ParcelCategory.ELECTRONICS, 40, 30, 8, 1.6, 950));
        Shipment a3 = ship(merchantApi, warehouse, nour, "EcoShip", "EC-ST", none, SimulationProfile.ON_TIME, "NG-1003",
                parcel("Phone cases (x3)", ParcelCategory.GENERAL, 20, 15, 10, 0.5, 450));
        collectAndDeliver(merchantApi, Arrays.asList(a1, a2, a3), true);

        store.setNow(LocalDateTime.of(2026, 11, 23, 10, 0));
        Shipment b1 = ship(merchantApi, warehouse, omarHome, "FastEx", "FX-ST", signed, SimulationProfile.ON_TIME, "NG-1010",
                parcel("Smart watch", ParcelCategory.ELECTRONICS, 15, 12, 10, 0.4, 3200));
        Shipment b2 = ship(merchantApi, warehouse, ahmed, "SwiftPost", "SP-EX", none, SimulationProfile.EXCEPTION_RESOLVED, "NG-1011",
                parcel("Bluetooth speaker", ParcelCategory.ELECTRONICS, 30, 20, 20, 2.2, 1800));
        Shipment b3 = ship(merchantApi, warehouse, tamer, "EcoShip", "EC-GX", none, SimulationProfile.LATE, "NG-1012",
                parcel("Power bank", ParcelCategory.ELECTRONICS, 18, 10, 5, 0.6, 700));
        collectAndDeliver(merchantApi, Arrays.asList(b1, b2, b3), true);

        store.setNow(LocalDateTime.of(2026, 12, 1, 10, 0));
        Shipment c1 = ship(merchantApi, warehouse, lailaHome, "FastEx", "FX-EX", none, SimulationProfile.ON_TIME, "NG-1020",
                parcel("Tablet", ParcelCategory.ELECTRONICS, 30, 22, 6, 1.1, 2600),
                parcel("Tablet cover and stylus", ParcelCategory.ELECTRONICS, 28, 20, 4, 0.4, 600));
        Shipment c2 = ship(merchantApi, warehouse, hassan, "SwiftPost", "SP-ST", none, SimulationProfile.ON_TIME, "NG-1021",
                parcel("USB hub and cables", ParcelCategory.ELECTRONICS, 25, 18, 8, 0.8, 520));
        Shipment c3 = ship(merchant2Api, workshop, lailaFromCotton, "EcoShip", "EC-ST", none, SimulationProfile.ON_TIME, "CC-301",
                parcel("Cotton bed sheets", ParcelCategory.CLOTHING, 45, 35, 15, 2.8, 1350));
        collectAndDeliver(merchantApi, Arrays.asList(c1, c2), true);
        collectAndDeliver(merchant2Api, Arrays.asList(c3), true);

        store.setNow(LocalDateTime.of(2026, 12, 6, 10, 0));
        Shipment d1 = ship(merchantApi, warehouse, omarHome, "FastEx", "FX-EX", none, SimulationProfile.ON_TIME, "NG-1030",
                parcel("Mechanical keyboard", ParcelCategory.ELECTRONICS, 48, 18, 6, 1.3, 2100));
        Shipment d2 = ship(merchantApi, warehouse, nour, "EcoShip", "EC-ST", insured, SimulationProfile.LOST, "NG-1031",
                parcel("Gaming console", ParcelCategory.ELECTRONICS, 40, 30, 15, 4.2, 4200));
        Shipment d3 = ship(merchantApi, warehouse, lailaHome, "SwiftPost", "SP-EX", none, SimulationProfile.ON_TIME, "NG-1032",
                parcel("Gourmet food basket", ParcelCategory.PERISHABLE, 35, 30, 25, 3.5, 1200));
        collectAndDeliver(merchantApi, Arrays.asList(d1, d2, d3), true);

        store.setNow(LocalDateTime.of(2026, 12, 9, 9, 0));
        Shipment e1 = ship(merchantApi, warehouse, omarHome, "FastEx", "FX-SD", none, SimulationProfile.ON_TIME, "NG-1040",
                parcel("Phone charger", ParcelCategory.ELECTRONICS, 12, 10, 6, 0.3, 350));
        Shipment e2 = ship(merchantApi, warehouse, ahmed, "FastEx", "FX-EX", none, SimulationProfile.ON_TIME, "NG-1041",
                parcel("Action camera", ParcelCategory.ELECTRONICS, 20, 15, 12, 0.7, 3900));
        collectAndDeliver(merchantApi, Arrays.asList(e1, e2), false);
        dispatchApi.syncTrackingToEnd(e1);
        for (int i = 0; i < 3; i++) dispatchApi.syncTracking(e2, true);   // leave e2 in transit

        // Returns and claims, decided "today"
        store.setNow(LocalDateTime.of(2026, 12, 11, 8, 30));
        customerApi.startReturn(b1, ReturnReason.CHANGED_MIND, ItemCondition.UNOPENED, "Bought the wrong size strap");   // rejected: window
        customerApi.startReturn(d1, ReturnReason.CHANGED_MIND, ItemCondition.UNOPENED, "Prefer a quieter keyboard");     // approved
        customer2Api.startReturn(d3, ReturnReason.CHANGED_MIND, ItemCondition.UNOPENED, "Not needed any more");          // rejected: perishable
        ReturnRequest done = customer2Api.startReturn(c1, ReturnReason.WRONG_ITEM, ItemCondition.UNOPENED, "Received 64GB instead of 128GB");
        collectAndDeliver(merchantApi, Arrays.asList(done.getReturnShipment()), true);                                 // completes return

        merchantApi.fileClaim(a2, ClaimType.LATE, 120, "Arrived a day after the promised date");
        merchantApi.fileClaim(d2, ClaimType.LOST, 4200, "Courier reports the console missing at the hub");
        customer2Api.fileClaim(d3, ClaimType.DAMAGED, 1200, "Basket arrived crushed, two jars broken");
        merchantApi.fileClaim(b2, ClaimType.DAMAGED, 300, "Speaker grille dented on arrival");                         // rejected: > 7 days

        merchantApi.saveTemplate("Weekly restock - Alex showroom",
                ship(merchantApi, warehouse, alexShowroom, "SwiftPost", "SP-ST", none, null, "RESTOCK",
                        parcel("Accessories restock box", ParcelCategory.GENERAL, 50, 40, 40, 9.5, 5000)));
    }

    private void currentWork() {
        OptionalServices none = OptionalServices.none();
        Carrier fastEx = store.findCarrier("FastEx");
        // Created only (no label yet)
        ShipmentBuilder draft = new ShipmentBuilder("merchant").from(warehouse).to(lailaHome).reference("NG-1050")
                .addItem(parcel("Noise-cancelling earbuds", ParcelCategory.ELECTRONICS, 12, 10, 6, 0.3, 2800));
        ShippingRequest req = ShippingRequest.forItem("Cairo", "Alexandria", draft.buildContents(), null, none);
        draft.withQuote(new RateComparisonService(store.getCarriers()).quoteFor(fastEx, fastEx.findService("FX-EX"), req));
        merchantApi.createShipment(draft);

        // Labelled, waiting for pickup request
        ship(merchantApi, warehouse, hassan, "SwiftPost", "SP-EX", none, null, "NG-1051",
                parcel("E-reader", ParcelCategory.ELECTRONICS, 20, 15, 3, 0.5, 2300));
        // Pickup requested but not yet confirmed by dispatch
        Shipment p1 = ship(merchantApi, warehouse, nour, "EcoShip", "EC-GX", none, SimulationProfile.EXCEPTION_RESOLVED, "NG-1052",
                parcel("Fitness tracker", ParcelCategory.ELECTRONICS, 15, 10, 6, 0.3, 1500));
        Shipment p2 = ship(merchantApi, warehouse, tamer, "EcoShip", "EC-ST", none, SimulationProfile.ON_TIME, "NG-1053",
                parcel("Desk lamp", ParcelCategory.GENERAL, 45, 20, 20, 1.9, 650));
        merchantApi.requestPickup(Arrays.asList(p1, p2), PickupService.nextWorkingDay(store.now().toLocalDate()), PickupSlot.AFTERNOON);
    }
}
