package com.parcelhub.tracking;

import java.time.LocalDateTime;

/** A normalized tracking scan. */
public class TrackingEvent {
    private final LocalDateTime time;
    private final TrackingEventType type;
    private final String location;
    private final String detail;
    private final String rawCode;
    private final String source;

    public TrackingEvent(LocalDateTime time, TrackingEventType type, String location, String detail,
                         String rawCode, String source) {
        this.time = time;
        this.type = type;
        this.location = location;
        this.detail = detail;
        this.rawCode = rawCode;
        this.source = source;
    }

    public LocalDateTime getTime() { return time; }
    public TrackingEventType getType() { return type; }
    public String getLocation() { return location; }
    public String getDetail() { return detail; }
    /** The original vendor code before adaptation (e.g. "POD", "05", "HANDED_OVER"). */
    public String getRawCode() { return rawCode; }
    /** Where the scan came from (carrier feed or manual dispatch entry). */
    public String getSource() { return source; }

    @Override
    public String toString() {
        return type + " @ " + location + " — " + detail;
    }
}
