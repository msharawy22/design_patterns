package com.parcelhub.model;

import com.parcelhub.notify.EmailChannel;
import com.parcelhub.notify.NotificationChannel;

/** PATTERN: Factory Method — ConcreteCreator (merchants are notified by e-mail). */
public class Merchant extends User {
    private String companyName;

    public Merchant(String id, String username, String password, String fullName, String email, String phone, String companyName) {
        super(id, username, password, fullName, email, phone);
        this.companyName = companyName;
    }

    @Override
    protected NotificationChannel createNotificationChannel() {
        return new EmailChannel();
    }

    @Override
    public Role getRole() {
        return Role.MERCHANT;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }
}
