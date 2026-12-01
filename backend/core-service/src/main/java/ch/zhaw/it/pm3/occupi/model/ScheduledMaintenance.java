package ch.zhaw.it.pm3.occupi.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents a scheduled maintenance window.
 * Start and end times are stored as ISO-8601 strings (UTC).
 */
public class ScheduledMaintenance {

    private String id;
    private String message;
    private String severity;
    private String startTime;  // ISO-8601 UTC, e.g. "2026-05-15T14:00:00Z"
    private String endTime;    // ISO-8601 UTC

    public ScheduledMaintenance() {
        this.id = UUID.randomUUID().toString();
        this.severity = "INFO";
    }

    public ScheduledMaintenance(String message, String severity, String startTime, String endTime) {
        this();
        this.message = message;
        this.severity = severity;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    /** Returns true if the window is currently active (now >= start && now < end). */
    public boolean isActive() {
        try {
            Instant now = Instant.now();
            return !now.isBefore(Instant.parse(startTime)) && now.isBefore(Instant.parse(endTime));
        } catch (Exception e) {
            return false;
        }
    }

    /** Returns true if the window has completely passed. */
    public boolean isExpired() {
        try {
            return Instant.now().isAfter(Instant.parse(endTime));
        } catch (Exception e) {
            return false;
        }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    @Override
    public String toString() {
        return "ScheduledMaintenance{id='" + id + "', severity='" + severity +
               "', startTime='" + startTime + "', endTime='" + endTime + "'}";
    }
}
