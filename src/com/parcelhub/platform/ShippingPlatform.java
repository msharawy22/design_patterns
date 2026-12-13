package com.parcelhub.platform;

import com.parcelhub.carrier.Carrier;
import com.parcelhub.claims.Claim;
import com.parcelhub.claims.ClaimType;
import com.parcelhub.model.Address;
import com.parcelhub.model.Role;
import com.parcelhub.model.User;
import com.parcelhub.notify.Notification;
import com.parcelhub.pickup.AuditEntry;
import com.parcelhub.pickup.Pickup;
import com.parcelhub.pickup.PickupSlot;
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
import java.util.List;
import java.util.Set;

/**
 * The single entry point the GUI uses.
 * PATTERN: Facade — the simplified interface over all subsystems.
 * PATTERN: Proxy — the Subject interface shared by the real facade and its protection proxy.
 */
public interface ShippingPlatform {
    User getCurrentUser();

    LocalDateTime getNow();

    // ---- accounts & address book
    List<User> listUsers();

    User registerUser(Role role, String username, String password, String fullName, String email, String phone, String company);

    void setUserActive(User user, boolean active);

    void changeOwnPassword(String oldPassword, String newPassword);

    List<Address> getAddressBook();

    Address saveAddress(Address address);

    void deleteAddress(Address address);

    // ---- couriers & quotes
    List<Carrier> getCarriers();

    List<Quote> compareRates(ShippingRequest request, QuoteSelectionStrategy strategy);

    List<String> getLastSkippedServices();

    // ---- shipments & labels
    Shipment createShipment(ShipmentBuilder builder);

    List<Shipment> getShipments();

    void generateLabel(Shipment shipment);

    /** format: "Courier default", "Text", "HTML" or "ZPL". */
    String renderLabel(Shipment shipment, String format);

    void cancelShipment(Shipment shipment);

    Shipment repeatShipment(Shipment shipment);

    void saveTemplate(String name, Shipment shipment);

    Set<String> getTemplateNames();

    Shipment createFromTemplate(String name);

    // ---- pickups & dispatch
    List<Pickup> getPickups();

    Pickup requestPickup(List<Shipment> shipments, LocalDate date, PickupSlot slot);

    void confirmPickup(Pickup pickup);

    void reschedulePickup(Pickup pickup, LocalDate date, PickupSlot slot);

    void cancelPickup(Pickup pickup);

    String undoLastDispatchAction();

    String peekUndo();

    List<AuditEntry> getAuditLog();

    // ---- tracking
    List<TrackingEvent> syncTracking(Shipment shipment, boolean advanceCarrier);

    List<TrackingEvent> syncTrackingToEnd(Shipment shipment);

    void reportDeliveryException(Shipment shipment, String reason);

    void resolveDeliveryException(Shipment shipment, String note);

    List<ExceptionAlert> getExceptionAlerts();

    // ---- returns, claims, reports, notifications
    List<ReturnRequest> getReturns();

    ReturnRequest startReturn(Shipment shipment, ReturnReason reason, ItemCondition condition, String comment);

    List<Claim> getClaims();

    Claim fileClaim(Shipment shipment, ClaimType type, double amount, String description);

    void decideClaim(Claim claim, boolean approve, String note);

    ReportResult generateReport(ReportType type, List<Shipment> scope);

    List<Notification> getMyNotifications();
}
