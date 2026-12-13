package com.parcelhub.notify;

/** PATTERN: Factory Method — ConcreteProduct (in-app inbox). */
public class DashboardChannel implements NotificationChannel {
    @Override
    public String getName() {
        return "Dashboard";
    }

    @Override
    public String resolveContact(String email, String phone, String username) {
        return "@" + username;
    }
}
