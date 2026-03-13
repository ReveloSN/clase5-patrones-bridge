package hospital.core;

import java.time.LocalDateTime;

public class Alert {
    private final String patientId;
    private final String deviceId;
    private final AlertLevel level;
    private final String message;
    private final LocalDateTime timestamp;

    public Alert(String patientId, String deviceId, AlertLevel level, String message, LocalDateTime timestamp) {
        this.patientId = patientId;
        this.deviceId = deviceId;
        this.level = level;
        this.message = message;
        this.timestamp = timestamp;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public AlertLevel getLevel() {
        return level;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return "[" + timestamp + "] " + level + " Patient " + patientId + " Device " + deviceId + " - " + message;
    }
}
