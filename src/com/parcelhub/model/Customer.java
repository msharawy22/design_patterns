package com.parcelhub.model;

import com.parcelhub.notify.NotificationChannel;
import com.parcelhub.notify.SmsChannel;

/** PATTERN: Factory Method — ConcreteCreator (customers are notified by SMS). */
public class Customer extends User {
    public Customer(String id, String username, String password, String fullName, String email, String phone) {
        super(id, username, password, fullName, email, phone);
    }

    @Override
    protected NotificationChannel createNotificationChannel() {
        return new SmsChannel();
    }

    @Override
    public Role getRole() {
        return Role.CUSTOMER;
    }
}
