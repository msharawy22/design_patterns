package com.parcelhub.notify;

/** PATTERN: Factory Method — ConcreteProduct. */
public class EmailChannel implements NotificationChannel {
    @Override
    public String getName() {
        return "E-mail";
    }

    @Override
    public String resolveContact(String email, String phone, String username) {
        return email;
    }
}
