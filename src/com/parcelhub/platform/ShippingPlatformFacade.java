package com.parcelhub.platform;

import com.parcelhub.carrier.Carrier;
import com.parcelhub.claims.Claim;
import com.parcelhub.claims.ClaimService;
import com.parcelhub.claims.ClaimType;
import com.parcelhub.core.DataStore;
import com.parcelhub.label.HtmlLabelRenderer;
import com.parcelhub.label.Label;
import com.parcelhub.label.LabelRenderer;
import com.parcelhub.label.PlainTextLabelRenderer;
import com.parcelhub.label.ReturnLabel;
import com.parcelhub.label.ShippingLabel;
import com.parcelhub.label.ZplLabelRenderer;
import com.parcelhub.model.Address;
import com.parcelhub.model.Role;
import com.parcelhub.model.User;
import com.parcelhub.notify.Notification;
import com.parcelhub.pickup.AuditEntry;
import com.parcelhub.pickup.CancelPickupCommand;
import com.parcelhub.pickup.ConfirmPickupCommand;
import com.parcelhub.pickup.DispatchCommandManager;
import com.parcelhub.pickup.Pickup;
import com.parcelhub.pickup.PickupService;
import com.parcelhub.pickup.PickupSlot;
import com.parcelhub.pickup.ReschedulePickupCommand;
import com.parcelhub.pickup.RequestPickupCommand;
import com.parcelhub.quote.Quote;
import com.parcelhub.quote.QuoteSelectionStrategy;
import com.parcelhub.quote.RateComparisonService;
import com.parcelhub.quote.ShippingRequest;
import com.parcelhub.reports.ReportResult;
import com.parcelhub.reports.ReportType;
import com.parcelhub.returns.ItemCondition;
import com.parcelhub.returns.ReturnReason;
import com.parcelhub.returns.ReturnRequest;
import com.parcelhub.returns.ReturnService;
import com.parcelhub.returns.ReturnStatus;
import com.parcelhub.shipment.Shipment;
import com.parcelhub.shipment.ShipmentBuilder;
import com.parcelhub.shipment.observer.ExceptionAlert;
import com.parcelhub.shipment.observer.StandardObservers;
import com.parcelhub.shipment.state.CreatedState;
import com.parcelhub.tracking.TrackingEvent;
import com.parcelhub.tracking.TrackingSyncService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * PATTERN: Facade (Structural) — Facade.
 * <p>
 * Booking one parcel touches rate comparison, the builder, observers, the courier's tracking
 * adapter, label rendering, the pickup command manager, return/claim chains and reports. The
 * GUI would be tightly coupled to a dozen classes; instead every screen calls one simple method
 * here and the facade coordinates the subsystems in the right order.
 * <p>
 * It is also the RealSubject behind {@link SecuredShippingPlatformProxy}: it performs no
 * permission checks itself.
 */
public class ShippingPlatformFacade implements ShippingPlatform {
    private final User user;
    private final DataStore store = DataStore.getInstance();
    private final AuthService auth = new AuthService();
    private final PickupService pickupService = new PickupService();
    private final TrackingSyncService trackingService = new TrackingSyncService();
    private final ReturnService returnService = new ReturnService();
    private final ClaimService claimService = new ClaimService();
    private List<String> lastSkipped = new ArrayList<>();

    public ShippingPlatformFacade(User user) {
        this.user = user;
    }

    @Override
    public User getCurrentUser() {
        return user;
    }

    @Override
    public LocalDateTime getNow() {
        return store.now();
    }

    // ------------------------------------------------------------ accounts & addresses
    @Override
    public List<User> listUsers() {
        return new ArrayList<>(store.getUsers());
    }

    @Override
    public User registerUser(Role role, String username, String password, String fullName, String email, String phone, String company) {
        return auth.createUser(role, username, password, fullName, email, phone, company);
    }

    @Override
    public void setUserActive(User target, boolean active) {
        if (target == user && !active) throw new IllegalArgumentException("You cannot deactivate your own account.");
        target.setActive(active);
        store.audit(user.getUsername(), (active ? "Activated " : "Deactivated ") + target.getUsername(), "OK");
    }

    @Override
    public void changeOwnPassword(String oldPassword, String newPassword) {
        user.changePassword(oldPassword, newPassword);
        store.audit(user.getUsername(), "Changed password", "OK");
    }

    @Override
    public List<Address> getAddressBook() {
        List<Address> result = new ArrayList<>();
        for (Address a : store.getAddresses()) {
            if (user.getRole() == Role.ADMIN || a.getOwnerUsername().equals(user.getUsername())) result.add(a);
        }
        return result;
    }

    @Override
    public Address saveAddress(Address a) {
        List<String> errors = a.validate();
        if (!errors.isEmpty()) throw new IllegalArgumentException(String.join("\n", errors));
        if (a.getOwnerUsername() == null) a.setOwnerUsername(user.getUsername());
        if (a.getId() == null) {
            a.setId(store.nextId("ADR"));
            store.getAddresses().add(a);
        }
        if (a.isDefaultSender()) {
            for (Address other : store.getAddresses()) {
                if (other != a && other.getOwnerUsername().equals(a.getOwnerUsername())) other.setDefaultSender(false);
            }
        }
        return a;
    }

    @Override
    public void deleteAddress(Address a) {
        store.getAddresses().remove(a);
    }

    // ------------------------------------------------------------ couriers & quotes
    @Override
    public List<Carrier> getCarriers() {
        return new ArrayList<>(store.getCarriers());
    }

    @Override
    public List<Quote> compareRates(ShippingRequest request, QuoteSelectionStrategy strategy) {
        RateComparisonService service = new RateComparisonService(store.getCarriers());
        List<Quote> quotes = service.compare(request, strategy);
        lastSkipped = service.getLastSkipped();
        return quotes;
    }

    @Override
    public List<String> getLastSkippedServices() {
        return lastSkipped;
    }

    // ------------------------------------------------------------ shipments & labels
    @Override
    public Shipment createShipment(ShipmentBuilder builder) {
        Shipment s = builder.build();
        StandardObservers.attachTo(s);
        store.getShipments().add(0, s);
        store.audit(user.getUsername(), "Created shipment " + s.getId() + " with " + s.getQuote().getDescription(), "OK");
        return s;
    }

    @Override
    public List<Shipment> getShipments() {
        return new ArrayList<>(store.getShipments());
    }

    @Override
    public void generateLabel(Shipment s) {
        boolean firstTime = s.getState() instanceof CreatedState;
        s.generateLabel();
        if (firstTime) {
            s.getCarrier().getTrackingFeed().registerShipment(s.getTrackingNumber(), s.getSender().getCity(),
                    s.getRecipient().getCity(), s.getLabelCreatedAt(), s.getQuote().getEstimatedDays(), s.getSimulationProfile());
        }
    }

    @Override
    public String renderLabel(Shipment s, String format) {
        if (s.getState() instanceof CreatedState) {
            generateLabel(s);
        }
        if (s.getLabelCreatedAt() == null) {
            throw new IllegalStateException("No label exists for a shipment that is '" + s.getStateName() + "'.");
        }
        LabelRenderer renderer;
        switch (format) {
            case "Text": renderer = new PlainTextLabelRenderer(); break;
            case "HTML": renderer = new HtmlLabelRenderer(); break;
            case "ZPL": renderer = new ZplLabelRenderer(); break;
            default: renderer = s.getCarrier().createDefaultLabelRenderer();
        }
        Label label;
        ReturnRequest rr = s.isReturnShipment() ? store.findReturnByReturnShipment(s) : null;
        label = rr != null ? new ReturnLabel(rr, renderer) : new ShippingLabel(s, renderer);
        return label.render();
    }

    @Override
    public void cancelShipment(Shipment s) {
        s.cancel("cancelled by " + user.getUsername());
        store.audit(user.getUsername(), "Cancelled shipment " + s.getId(), "OK");
    }

    @Override
    public Shipment repeatShipment(Shipment s) {
        if (s.isReturnShipment()) throw new IllegalArgumentException("Return shipments cannot be repeated.");
        Shipment copy = s.copy();
        StandardObservers.attachTo(copy);
        store.getShipments().add(0, copy);
        store.audit(user.getUsername(), "Repeated " + s.getId() + " as " + copy.getId(), "OK");
        return copy;
    }

    @Override
    public void saveTemplate(String name, Shipment s) {
        if (s.isReturnShipment()) throw new IllegalArgumentException("Return shipments cannot be saved as templates.");
        store.getTemplateRegistry().save(user.getUsername(), name, s);
    }

    @Override
    public Set<String> getTemplateNames() {
        return store.getTemplateRegistry().names(user.getUsername());
    }

    @Override
    public Shipment createFromTemplate(String name) {
        Shipment s = store.getTemplateRegistry().create(user.getUsername(), name);
        StandardObservers.attachTo(s);
        store.getShipments().add(0, s);
        store.audit(user.getUsername(), "Created " + s.getId() + " from template '" + name + "'", "OK");
        return s;
    }

    // ------------------------------------------------------------ pickups (Command pattern)
    private DispatchCommandManager commands() {
        return store.getCommandManager();
    }

    @Override
    public List<Pickup> getPickups() {
        return new ArrayList<>(store.getPickups());
    }

    @Override
    public Pickup requestPickup(List<Shipment> shipments, LocalDate date, PickupSlot slot) {
        RequestPickupCommand cmd = new RequestPickupCommand(pickupService, user.getUsername(), shipments, date, slot);
        commands().execute(cmd, user.getUsername());
        return cmd.getCreated();
    }

    @Override
    public void confirmPickup(Pickup p) {
        commands().execute(new ConfirmPickupCommand(pickupService, p, user.getUsername()), user.getUsername());
    }

    @Override
    public void reschedulePickup(Pickup p, LocalDate date, PickupSlot slot) {
        commands().execute(new ReschedulePickupCommand(pickupService, p, date, slot), user.getUsername());
    }

    @Override
    public void cancelPickup(Pickup p) {
        commands().execute(new CancelPickupCommand(pickupService, p), user.getUsername());
    }

    @Override
    public String undoLastDispatchAction() {
        return commands().undoLast(user.getUsername());
    }

    @Override
    public String peekUndo() {
        return commands().peekDescription(user.getUsername());
    }

    @Override
    public List<AuditEntry> getAuditLog() {
        return new ArrayList<>(store.getAuditLog());
    }

    // ------------------------------------------------------------ tracking
    @Override
    public List<TrackingEvent> syncTracking(Shipment s, boolean advanceCarrier) {
        return trackingService.sync(s, advanceCarrier);
    }

    @Override
    public List<TrackingEvent> syncTrackingToEnd(Shipment s) {
        return trackingService.syncToEnd(s);
    }

    @Override
    public void reportDeliveryException(Shipment s, String reason) {
        trackingService.reportException(s, reason, user.getUsername());
        store.audit(user.getUsername(), "Reported exception on " + s.getId() + ": " + reason, "OK");
    }

    @Override
    public void resolveDeliveryException(Shipment s, String note) {
        trackingService.resolveException(s, note, user.getUsername());
        store.audit(user.getUsername(), "Resolved exception on " + s.getId(), "OK");
    }

    @Override
    public List<ExceptionAlert> getExceptionAlerts() {
        return new ArrayList<>(store.getExceptionAlerts());
    }

    // ------------------------------------------------------------ returns & claims
    @Override
    public List<ReturnRequest> getReturns() {
        return new ArrayList<>(store.getReturns());
    }

    @Override
    public ReturnRequest startReturn(Shipment s, ReturnReason reason, ItemCondition condition, String comment) {
        ReturnRequest r = returnService.start(s, reason, condition, comment, user.getUsername());
        if (r.getStatus() == ReturnStatus.APPROVED) {
            generateLabel(r.getReturnShipment());
            User owner = store.findUser(s.getOwnerUsername());
            if (owner != null && owner != user) {
                owner.notify("Return " + r.getId() + " approved for " + s.getId(),
                        "Reason: " + r.getReason() + ". Book a pickup for return shipment " + r.getReturnShipment().getId()
                                + " (" + r.getReturnShipment().getTrackingNumber() + ") on the Pickups screen.");
            }
            user.notify("Return " + r.getId() + " approved", "Your return label for " + s.getId() + " is ready (tracking "
                    + r.getReturnShipment().getTrackingNumber() + "). The courier will collect it from you.");
        }
        store.audit(user.getUsername(), "Return " + r.getId() + " for " + s.getId(), r.getStatus().toString());
        return r;
    }

    @Override
    public List<Claim> getClaims() {
        return new ArrayList<>(store.getClaims());
    }

    @Override
    public Claim fileClaim(Shipment s, ClaimType type, double amount, String description) {
        Claim c = claimService.file(s, type, amount, description, user.getUsername());
        store.audit(user.getUsername(), "Claim " + c.getId() + " (" + type + ") on " + s.getId(), c.getStatus().toString());
        return c;
    }

    @Override
    public void decideClaim(Claim c, boolean approve, String note) {
        claimService.decide(c, user, approve, note);
        store.audit(user.getUsername(), (approve ? "Approved " : "Rejected ") + "claim " + c.getId(), "OK");
    }

    // ------------------------------------------------------------ reports & notifications
    @Override
    public ReportResult generateReport(ReportType type, List<Shipment> scope) {
        return type.create().generate(scope);
    }

    @Override
    public List<Notification> getMyNotifications() {
        List<Notification> mine = new ArrayList<>();
        for (Notification n : store.getNotifications()) {
            if (user.getUsername().equals(n.getRecipientUsername())) mine.add(n);
        }
        return mine;
    }
}
