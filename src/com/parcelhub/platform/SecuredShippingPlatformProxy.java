package com.parcelhub.platform;

import com.parcelhub.carrier.Carrier;
import com.parcelhub.claims.Claim;
import com.parcelhub.claims.ClaimType;
import com.parcelhub.core.DataStore;
import com.parcelhub.model.Address;
import com.parcelhub.model.Permission;
import com.parcelhub.model.Role;
import com.parcelhub.model.User;
import com.parcelhub.notify.Notification;
import com.parcelhub.pickup.AuditEntry;
import com.parcelhub.pickup.Pickup;
import com.parcelhub.pickup.PickupSlot;
import com.parcelhub.pickup.PickupStatus;
import com.parcelhub.quote.Quote;
import com.parcelhub.quote.QuoteSelectionStrategy;
import com.parcelhub.quote.ShippingRequest;
import com.parcelhub.reports.ReportResult;
import com.parcelhub.reports.ReportType;
import com.parcelhub.returns.ItemCondition;
import com.parcelhub.returns.ReturnReason;
import com.parcelhub.returns.ReturnRequest;
import com.parcelhub.shipment.Shipment;
import com.parcelhub.shipment.ShipmentBuilder;
import com.parcelhub.shipment.observer.ExceptionAlert;
import com.parcelhub.tracking.TrackingEvent;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * PATTERN: Proxy (Structural) — Protection Proxy.
 * <p>
 * Merchants, dispatch staff, customers and administrators share one platform but may do very
 * different things, and must only see their own data. Rather than scattering role checks over
 * the facade and every screen, this proxy implements the same interface, checks the role's
 * permissions and data ownership, filters lists, records denied attempts in the audit log,
 * and only then delegates to the real facade.
 */
public class SecuredShippingPlatformProxy implements ShippingPlatform {
    private final ShippingPlatform real;
    private final User user;

    public SecuredShippingPlatformProxy(User user) {
        this(user, new ShippingPlatformFacade(user));
    }

    public SecuredShippingPlatformProxy(User user, ShippingPlatform real) {
        this.user = user;
        this.real = real;
    }

    // ------------------------------------------------------------ checks
    private void require(Permission p, String action) {
        if (!user.can(p)) deny(action);
    }

    private void deny(String action) {
        DataStore.getInstance().audit(user.getUsername(), action, "ACCESS DENIED");
        throw new AccessDeniedException(user.getRole() + " accounts are not allowed to " + action + ".");
    }

    /** Ownership rule: who may see a given shipment. */
    public boolean canSee(Shipment s) {
        if (!user.isActive()) return false;               // deactivated accounts lose access immediately
        if (user.can(Permission.VIEW_ALL_SHIPMENTS)) return true;
        if (user.getRole() == Role.MERCHANT) return s.getOwnerUsername().equals(user.getUsername());
        if (user.getRole() == Role.CUSTOMER) {
            return isMe(s.getRecipient()) || (s.isReturnShipment() && isMe(s.getSender()));
        }
        return false;
    }

    /**
     * A customer is matched to a parcel address by e-mail AND mobile number. E-mail alone is not
     * enough: anyone could self-register with a recipient's (unverified) e-mail and see their parcels.
     */
    private boolean isMe(Address a) {
        return a != null && user.getEmail() != null && user.getEmail().equalsIgnoreCase(a.getEmail())
                && digits(user.getPhone()).equals(digits(a.getPhone())) && !digits(a.getPhone()).isEmpty();
    }

    private static String digits(String v) {
        return v == null ? "" : v.replaceAll("\\D", "");
    }

    private void requireVisible(Shipment s, String action) {
        if (!canSee(s)) deny(action + " for shipment " + s.getId() + " (not yours)");
    }

    private void requireOwner(Shipment s, String action) {
        if (!user.isActive()) deny(action + " (account deactivated)");
        if (user.getRole() != Role.ADMIN && !s.getOwnerUsername().equals(user.getUsername())) {
            deny(action + " for shipment " + s.getId() + " (not yours)");
        }
    }

    // ------------------------------------------------------------ delegation
    @Override
    public User getCurrentUser() {
        return user;
    }

    @Override
    public LocalDateTime getNow() {
        return real.getNow();
    }

    @Override
    public List<User> listUsers() {
        require(Permission.MANAGE_USERS, "list user accounts");
        return real.listUsers();
    }

    @Override
    public User registerUser(Role role, String username, String password, String fullName, String email, String phone, String company) {
        require(Permission.MANAGE_USERS, "create user accounts");
        return real.registerUser(role, username, password, fullName, email, phone, company);
    }

    @Override
    public void setUserActive(User target, boolean active) {
        require(Permission.MANAGE_USERS, "activate or deactivate accounts");
        real.setUserActive(target, active);
    }

    @Override
    public void changeOwnPassword(String oldPassword, String newPassword) {
        real.changeOwnPassword(oldPassword, newPassword);
    }

    @Override
    public List<Address> getAddressBook() {
        require(Permission.MANAGE_ADDRESSES, "use the address book");
        return real.getAddressBook();
    }

    @Override
    public Address saveAddress(Address a) {
        require(Permission.MANAGE_ADDRESSES, "edit addresses");
        if (a.getOwnerUsername() != null && !a.getOwnerUsername().equals(user.getUsername()) && user.getRole() != Role.ADMIN) {
            deny("edit another user's address");
        }
        return real.saveAddress(a);
    }

    @Override
    public void deleteAddress(Address a) {
        require(Permission.MANAGE_ADDRESSES, "delete addresses");
        if (!a.getOwnerUsername().equals(user.getUsername()) && user.getRole() != Role.ADMIN) deny("delete another user's address");
        real.deleteAddress(a);
    }

    @Override
    public List<Carrier> getCarriers() {
        return real.getCarriers();
    }

    @Override
    public List<Quote> compareRates(ShippingRequest request, QuoteSelectionStrategy strategy) {
        require(Permission.COMPARE_RATES, "compare courier rates");
        return real.compareRates(request, strategy);
    }

    @Override
    public List<String> getLastSkippedServices() {
        return real.getLastSkippedServices();
    }

    @Override
    public Shipment createShipment(ShipmentBuilder builder) {
        require(Permission.CREATE_SHIPMENT, "create shipments");
        if (user.getRole() != Role.ADMIN) {
            if (!user.getUsername().equals(builder.getOwnerUsername())) {
                deny("create shipments on behalf of '" + builder.getOwnerUsername() + "'");
            }
            for (Address a : new Address[]{builder.getSender(), builder.getRecipient()}) {
                if (a != null && a.getOwnerUsername() != null && !a.getOwnerUsername().equals(user.getUsername())) {
                    deny("use another user's address book entry (" + a.getLabel() + ")");
                }
            }
        }
        return real.createShipment(builder);
    }

    @Override
    public List<Shipment> getShipments() {
        List<Shipment> visible = new ArrayList<>();
        for (Shipment s : real.getShipments()) {
            if (canSee(s)) visible.add(s);
        }
        return visible;
    }

    @Override
    public void generateLabel(Shipment s) {
        require(Permission.CREATE_SHIPMENT, "print labels");
        requireOwner(s, "print labels");
        real.generateLabel(s);
    }

    @Override
    public String renderLabel(Shipment s, String format) {
        requireVisible(s, "view labels");
        if (s.getLabelCreatedAt() == null && !user.can(Permission.CREATE_SHIPMENT)) deny("print new labels");
        return real.renderLabel(s, format);
    }

    @Override
    public void cancelShipment(Shipment s) {
        require(Permission.CANCEL_SHIPMENT, "cancel shipments");
        requireOwner(s, "cancel");
        real.cancelShipment(s);
    }

    @Override
    public Shipment repeatShipment(Shipment s) {
        require(Permission.CREATE_SHIPMENT, "repeat shipments");
        requireOwner(s, "repeat");
        return real.repeatShipment(s);
    }

    @Override
    public void saveTemplate(String name, Shipment s) {
        require(Permission.CREATE_SHIPMENT, "save shipment templates");
        requireOwner(s, "save as template");
        real.saveTemplate(name, s);
    }

    @Override
    public Set<String> getTemplateNames() {
        return real.getTemplateNames();
    }

    @Override
    public Shipment createFromTemplate(String name) {
        require(Permission.CREATE_SHIPMENT, "create shipments from templates");
        return real.createFromTemplate(name);
    }

    @Override
    public List<Pickup> getPickups() {
        List<Pickup> visible = new ArrayList<>();
        for (Pickup p : real.getPickups()) {
            if (user.can(Permission.MANAGE_PICKUPS) || (user.isActive() && p.getOwnerUsername().equals(user.getUsername()))) visible.add(p);
        }
        return visible;
    }

    @Override
    public Pickup requestPickup(List<Shipment> shipments, LocalDate date, PickupSlot slot) {
        require(Permission.REQUEST_PICKUP, "request pickups");
        for (Shipment s : shipments) requireOwner(s, "request a pickup");
        return real.requestPickup(shipments, date, slot);
    }

    @Override
    public void confirmPickup(Pickup p) {
        require(Permission.MANAGE_PICKUPS, "confirm pickups");
        real.confirmPickup(p);
    }

    @Override
    public void reschedulePickup(Pickup p, LocalDate date, PickupSlot slot) {
        require(Permission.MANAGE_PICKUPS, "reschedule pickups");
        real.reschedulePickup(p, date, slot);
    }

    @Override
    public void cancelPickup(Pickup p) {
        boolean ownRequest = user.isActive() && user.can(Permission.REQUEST_PICKUP)
                && p.getOwnerUsername().equals(user.getUsername()) && p.getStatus() == PickupStatus.REQUESTED;
        if (!user.can(Permission.MANAGE_PICKUPS) && !ownRequest) {
            deny("cancel pickup " + p.getId() + " (only dispatch, or the owner before confirmation)");
        }
        real.cancelPickup(p);
    }

    @Override
    public String undoLastDispatchAction() {
        require(Permission.MANAGE_PICKUPS, "undo dispatch actions");
        return real.undoLastDispatchAction();
    }

    @Override
    public String peekUndo() {
        return user.can(Permission.MANAGE_PICKUPS) ? real.peekUndo() : null;
    }

    @Override
    public List<AuditEntry> getAuditLog() {
        if (!user.can(Permission.MANAGE_PICKUPS) && !user.can(Permission.MANAGE_USERS)) deny("read the audit log");
        return real.getAuditLog();
    }

    @Override
    public List<TrackingEvent> syncTracking(Shipment s, boolean advanceCarrier) {
        require(Permission.SYNC_TRACKING, "import courier tracking events");
        return real.syncTracking(s, advanceCarrier);
    }

    @Override
    public List<TrackingEvent> syncTrackingToEnd(Shipment s) {
        require(Permission.SYNC_TRACKING, "import courier tracking events");
        return real.syncTrackingToEnd(s);
    }

    @Override
    public void reportDeliveryException(Shipment s, String reason) {
        require(Permission.SYNC_TRACKING, "report delivery exceptions");
        real.reportDeliveryException(s, reason);
    }

    @Override
    public void resolveDeliveryException(Shipment s, String note) {
        require(Permission.SYNC_TRACKING, "resolve delivery exceptions");
        real.resolveDeliveryException(s, note);
    }

    @Override
    public List<ExceptionAlert> getExceptionAlerts() {
        List<ExceptionAlert> visible = new ArrayList<>();
        List<Shipment> mine = getShipments();
        for (ExceptionAlert a : real.getExceptionAlerts()) {
            for (Shipment s : mine) {
                if (s.getId().equals(a.getShipmentId())) {
                    visible.add(a);
                    break;
                }
            }
        }
        return visible;
    }

    @Override
    public List<ReturnRequest> getReturns() {
        List<ReturnRequest> visible = new ArrayList<>();
        for (ReturnRequest r : real.getReturns()) if (canSee(r.getOriginal())) visible.add(r);
        return visible;
    }

    @Override
    public ReturnRequest startReturn(Shipment s, ReturnReason reason, ItemCondition condition, String comment) {
        require(Permission.START_RETURN, "start returns");
        requireVisible(s, "start a return");
        return real.startReturn(s, reason, condition, comment);
    }

    @Override
    public List<Claim> getClaims() {
        List<Claim> visible = new ArrayList<>();
        for (Claim c : real.getClaims()) {
            boolean reviewer = user.isActive() && c.getAssignedRole() != null
                    && (user.getRole() == c.getAssignedRole() || user.getRole() == Role.ADMIN);
            // customers see only the claims they filed themselves, not the merchant's own claims
            boolean visible_ = user.getRole() == Role.CUSTOMER
                    ? canSee(c.getShipment()) && user.getUsername().equals(c.getFiledBy())
                    : canSee(c.getShipment());
            if (visible_ || reviewer) visible.add(c);
        }
        return visible;
    }

    @Override
    public Claim fileClaim(Shipment s, ClaimType type, double amount, String description) {
        require(Permission.FILE_CLAIM, "file claims");
        requireVisible(s, "file a claim");
        return real.fileClaim(s, type, amount, description);
    }

    @Override
    public void decideClaim(Claim c, boolean approve, String note) {
        boolean allowed = c.getAssignedRole() == Role.ADMIN ? user.can(Permission.REVIEW_CLAIMS_ADMIN)
                : user.can(Permission.REVIEW_CLAIMS_SUPERVISOR);
        if (!allowed) deny("decide claim " + c.getId() + " (assigned to " + c.getAssignedRole() + ")");
        real.decideClaim(c, approve, note);
    }

    @Override
    public ReportResult generateReport(ReportType type, List<Shipment> scope) {
        require(Permission.VIEW_REPORTS, "view reports");
        List<Shipment> allowed = new ArrayList<>();
        for (Shipment s : scope) if (canSee(s)) allowed.add(s);
        return real.generateReport(type, allowed);
    }

    @Override
    public List<Notification> getMyNotifications() {
        return real.getMyNotifications();
    }
}
