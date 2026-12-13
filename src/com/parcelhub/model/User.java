package com.parcelhub.model;

import com.parcelhub.notify.NotificationChannel;

/**
 * PATTERN: Factory Method (Creational) — Creator.
 * <p>
 * Every user receives shipment notifications, but each role prefers a different
 * channel (merchants: e-mail, customers: SMS, dispatchers: dashboard inbox).
 * {@link #notify(String, String)} is written once here; the decision of WHICH
 * channel object to create is deferred to the subclasses through the factory
 * method {@link #createNotificationChannel()}.
 * <p>
 * The class also applies the OOP rules from Lab 1: private fields, getters, and a
 * password that can only be changed through a validating method.
 */
public abstract class User {
    public static final int MIN_PASSWORD_LENGTH = 8;

    private final String id;
    private final String username;
    private String password;
    private String fullName;
    private String email;
    private String phone;
    private boolean active = true;

    protected User(String id, String username, String password, String fullName, String email, String phone) {
        if (!isValidPassword(password)) {
            throw new IllegalArgumentException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        this.id = id;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
    }

    /** Factory method: each concrete user decides which notification channel it uses. */
    protected abstract NotificationChannel createNotificationChannel();

    public abstract Role getRole();

    /** Template code that relies on the factory method. */
    public final void notify(String subject, String message) {
        NotificationChannel channel = createNotificationChannel();
        channel.send(fullName, username, email, phone, subject, message);
    }

    public String getPreferredChannelName() {
        return createNotificationChannel().getName();
    }

    public static boolean isValidPassword(String pw) {
        return pw != null && pw.length() >= MIN_PASSWORD_LENGTH;
    }

    public boolean checkPassword(String candidate) {
        return password.equals(candidate);
    }

    public void changePassword(String oldPassword, String newPassword) {
        if (!checkPassword(oldPassword)) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        if (!isValidPassword(newPassword)) {
            throw new IllegalArgumentException("New password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        this.password = newPassword;
    }

    public boolean can(Permission p) {
        return active && getRole().has(p);
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return fullName + " (" + username + ", " + getRole() + ")";
    }
}
