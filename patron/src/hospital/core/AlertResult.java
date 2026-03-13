package hospital.core;

public class AlertResult {
    private final AlertLevel level;
    private final String message;

    public AlertResult(AlertLevel level, String message) {
        this.level = level;
        this.message = message;
    }

    public AlertLevel getLevel() {
        return level;
    }

    public String getMessage() {
        return message;
    }
}
