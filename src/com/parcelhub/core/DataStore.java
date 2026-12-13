package com.parcelhub.core;

import com.parcelhub.carrier.Carrier;
import com.parcelhub.claims.Claim;
import com.parcelhub.model.Address;
import com.parcelhub.model.User;
import com.parcelhub.notify.Notification;
import com.parcelhub.pickup.AuditEntry;
import com.parcelhub.pickup.DispatchCommandManager;
import com.parcelhub.pickup.Pickup;
import com.parcelhub.returns.ReturnRequest;
import com.parcelhub.shipment.Shipment;
import com.parcelhub.shipment.ShipmentTemplateRegistry;
import com.parcelhub.shipment.observer.ExceptionAlert;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * PATTERN: Singleton (Creational)
 * <p>
 * The whole platform must share exactly one in-memory "database": the same users,
 * shipments, pickups, audit log and simulated clock must be seen by the GUI, the
 * facade, the observers and the command history. A private constructor plus a lazily
 * created, thread-safe instance guarantees a single source of truth.
 */
public final class DataStore {

    private static volatile DataStore instance;

    private final List<User> users = new ArrayList<>();
    private final List<Address> addresses = new ArrayList<>();
    private final List<Carrier> carriers = new ArrayList<>();
    private final List<Shipment> shipments = new ArrayList<>();
    private final List<Pickup> pickups = new ArrayList<>();
    private final List<ReturnRequest> returns = new ArrayList<>();
    private final List<Claim> claims = new ArrayList<>();
    private final List<Notification> notifications = new ArrayList<>();
    private final List<AuditEntry> auditLog = new ArrayList<>();
    private final List<ExceptionAlert> exceptionAlerts = new ArrayList<>();
    private final Map<String, Integer> counters = new HashMap<>();
    private final DispatchCommandManager commandManager = new DispatchCommandManager();
    private final ShipmentTemplateRegistry templateRegistry = new ShipmentTemplateRegistry();

    /** Simulated clock so that demo data (deliveries, return windows, late claims) is reproducible. */
    private LocalDateTime now = LocalDateTime.of(2026, 12, 11, 9, 0);

    private DataStore() {
    }

    public static DataStore getInstance() {
        if (instance == null) {
            synchronized (DataStore.class) {
                if (instance == null) {
                    instance = new DataStore();
                }
            }
        }
        return instance;
    }

    /** Clears every collection (used by the scenario runner to start each scenario from a clean state). */
    public synchronized void reset() {
        users.clear();
        addresses.clear();
        carriers.clear();
        shipments.clear();
        pickups.clear();
        returns.clear();
        claims.clear();
        notifications.clear();
        auditLog.clear();
        exceptionAlerts.clear();
        counters.clear();
        commandManager.clear();
        templateRegistry.clear();
        now = LocalDateTime.of(2026, 12, 11, 9, 0);
    }

    public synchronized String nextId(String prefix) {
        int next = counters.getOrDefault(prefix, 0) + 1;
        counters.put(prefix, next);
        return prefix + "-" + String.format("%04d", next);
    }

    // ----- simulated clock -----
    public LocalDateTime now() {
        return now;
    }

    public void setNow(LocalDateTime now) {
        this.now = now;
    }

    // ----- collections -----
    public List<User> getUsers() {
        return users;
    }

    public List<Address> getAddresses() {
        return addresses;
    }

    public List<Carrier> getCarriers() {
        return carriers;
    }

    public List<Shipment> getShipments() {
        return shipments;
    }

    public List<Pickup> getPickups() {
        return pickups;
    }

    public List<ReturnRequest> getReturns() {
        return returns;
    }

    public List<Claim> getClaims() {
        return claims;
    }

    public List<Notification> getNotifications() {
        return notifications;
    }

    public List<AuditEntry> getAuditLog() {
        return auditLog;
    }

    public List<ExceptionAlert> getExceptionAlerts() {
        return exceptionAlerts;
    }

    public DispatchCommandManager getCommandManager() {
        return commandManager;
    }

    public ShipmentTemplateRegistry getTemplateRegistry() {
        return templateRegistry;
    }

    public void audit(String actor, String action, String result) {
        auditLog.add(0, new AuditEntry(now, actor, action, result));
    }

    // ----- lookups -----
    public User findUser(String username) {
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(username)) {
                return u;
            }
        }
        return null;
    }

    public Optional<User> findUserByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        for (User u : users) {
            if (email.equalsIgnoreCase(u.getEmail())) {
                return Optional.of(u);
            }
        }
        return Optional.empty();
    }

    public Carrier findCarrier(String name) {
        for (Carrier c : carriers) {
            if (c.getName().equalsIgnoreCase(name)) {
                return c;
            }
        }
        return null;
    }

    public Shipment findShipment(String id) {
        for (Shipment s : shipments) {
            if (s.getId().equals(id)) {
                return s;
            }
        }
        return null;
    }

    public Pickup findPickup(String id) {
        for (Pickup p : pickups) {
            if (p.getId().equals(id)) {
                return p;
            }
        }
        return null;
    }

    public ReturnRequest findReturnByReturnShipment(Shipment returnShipment) {
        for (ReturnRequest r : returns) {
            if (r.getReturnShipment() == returnShipment) {
                return r;
            }
        }
        return null;
    }
}
