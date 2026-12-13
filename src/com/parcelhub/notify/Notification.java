package com.parcelhub.notify;

import java.time.LocalDateTime;

/** A message that was (simulated as) sent to a user or recipient. */
public class Notification {
    private final LocalDateTime time;
    private final String channel;
    private final String recipientName;
    private final String recipientUsername;
    private final String contact;
    private final String subject;
    private final String body;

    public Notification(LocalDateTime time, String channel, String recipientName, String recipientUsername,
                        String contact, String subject, String body) {
        this.time = time;
        this.channel = channel;
        this.recipientName = recipientName;
        this.recipientUsername = recipientUsername;
        this.contact = contact;
        this.subject = subject;
        this.body = body;
    }

    public LocalDateTime getTime() { return time; }
    public String getChannel() { return channel; }
    public String getRecipientName() { return recipientName; }
    public String getRecipientUsername() { return recipientUsername; }
    public String getContact() { return contact; }
    public String getSubject() { return subject; }
    public String getBody() { return body; }
}
