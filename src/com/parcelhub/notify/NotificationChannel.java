package com.parcelhub.notify;

import com.parcelhub.core.DataStore;

/** PATTERN: Factory Method — Product interface. */
public interface NotificationChannel {
    String getName();

    String resolveContact(String email, String phone, String username);

    default void send(String recipientName, String username, String email, String phone, String subject, String body) {
        DataStore store = DataStore.getInstance();
        Notification n = new Notification(store.now(), getName(), recipientName, username,
                resolveContact(email, phone, username), subject, body);
        store.getNotifications().add(0, n);
    }
}
