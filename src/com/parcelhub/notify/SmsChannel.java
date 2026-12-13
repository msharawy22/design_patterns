package com.parcelhub.notify;

/** PATTERN: Factory Method — ConcreteProduct. */
public class SmsChannel implements NotificationChannel {
    @Override
    public String getName() {
        return "SMS";
    }

    @Override
    public String resolveContact(String email, String phone, String username) {
        return phone;
    }
}
