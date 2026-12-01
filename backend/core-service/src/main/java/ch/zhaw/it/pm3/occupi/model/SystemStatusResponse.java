package ch.zhaw.it.pm3.occupi.model;

/**
 * DTO for system status information, including maintenance status.
 * Used for both GET and PUT operations to communicate system status
 * between backend and frontend.
 */
public class SystemStatusResponse {

    public static final int DEFAULT_EVENT_VISIBLE_MONTHS = 3;

    private boolean maintenanceEnabled;
    private String message;
    private String severity;
    private int eventVisibleMonths;

    /**
     * Non-null when this status comes from an active scheduled window.
     * The frontend uses it to track per-window banner dismissal.
     */
    private String scheduledId;

    // Constructors
    public SystemStatusResponse() {
        this(false, "", "INFO", DEFAULT_EVENT_VISIBLE_MONTHS);
    }

    public SystemStatusResponse(boolean maintenanceEnabled, String message, String severity) {
        this(maintenanceEnabled, message, severity, DEFAULT_EVENT_VISIBLE_MONTHS);
    }

    public SystemStatusResponse(boolean maintenanceEnabled, String message, String severity, int eventVisibleMonths) {
        this.maintenanceEnabled = maintenanceEnabled;
        this.message = message;
        this.severity = severity;
        this.eventVisibleMonths = eventVisibleMonths;
    }

    // Getters and Setters
    public boolean isMaintenanceEnabled() {
        return maintenanceEnabled;
    }

    public void setMaintenanceEnabled(boolean maintenanceEnabled) {
        this.maintenanceEnabled = maintenanceEnabled;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public int getEventVisibleMonths() {
        return eventVisibleMonths;
    }

    public void setEventVisibleMonths(int eventVisibleMonths) {
        this.eventVisibleMonths = eventVisibleMonths;
    }

    public String getScheduledId() {
        return scheduledId;
    }

    public void setScheduledId(String scheduledId) {
        this.scheduledId = scheduledId;
    }

    @Override
    public String toString() {
        return "SystemStatusResponse{" +
                "maintenanceEnabled=" + maintenanceEnabled +
                ", message='" + message + '\'' +
                ", severity='" + severity + '\'' +
                ", eventVisibleMonths=" + eventVisibleMonths +
                ", scheduledId='" + scheduledId + '\'' +
                '}';
    }
}
