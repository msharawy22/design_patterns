package com.parcelhub.model;

import com.parcelhub.notify.DashboardChannel;
import com.parcelhub.notify.NotificationChannel;

/** PATTERN: Factory Method — ConcreteCreator (dispatchers read alerts in the dashboard inbox). */
public class DispatchStaff extends User {
    public DispatchStaff(String id, String username, String password, String fullName, String email, String phone) {
        super(id, username, password, fullName, email, phone);
    }

    @Override
    protected NotificationChannel createNotificationChannel() {
        return new DashboardChannel();
    }

    @Override
    public Role getRole() {
        return Role.DISPATCH;
    }
}
