package hospital.core;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AlertService {
    private final AlertPolicy policy;
    private final List<Alert> alerts = new ArrayList<>();

    public AlertService(AlertPolicy policy) {
        this.policy = policy;
    }

    public AlertPolicy getPolicy() {
        return policy;
    }

    public Alert evaluateAndStore(Patient patient, String deviceId, VitalSigns vitalSigns) {
        AlertResult result = policy.evaluate(patient, vitalSigns);
        if (result.getLevel() == AlertLevel.NORMAL) {
            return null;
        }
        Alert alert = new Alert(patient.getId(), deviceId, result.getLevel(), result.getMessage(), LocalDateTime.now());
        alerts.add(alert);
        return alert;
    }

    public List<Alert> getAlerts() {
        return Collections.unmodifiableList(alerts);
    }
}
