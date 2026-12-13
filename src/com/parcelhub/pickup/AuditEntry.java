package com.parcelhub.pickup;

import java.time.LocalDateTime;

/** One line of the dispatch / security audit trail. */
public class AuditEntry {
    private final LocalDateTime time;
    private final String actor;
    private final String action;
    private final String result;

    public AuditEntry(LocalDateTime time, String actor, String action, String result) {
        this.time = time;
        this.actor = actor;
        this.action = action;
        this.result = result;
    }

    public LocalDateTime getTime() { return time; }
    public String getActor() { return actor; }
    public String getAction() { return action; }
    public String getResult() { return result; }
}
