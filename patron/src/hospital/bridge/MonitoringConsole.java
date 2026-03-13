package hospital.bridge;

import hospital.core.Alert;
import hospital.core.AlertService;
import hospital.core.VitalSigns;
import hospital.device.MedicalDevice;

// Bridge pattern: the console abstraction delegates transport to Connection implementors.
public abstract class MonitoringConsole {
    private final String name;
    private final Connection connection;
    private final AlertService alertService;

    protected MonitoringConsole(String name, Connection connection, AlertService alertService) {
        this.name = name;
        this.connection = connection;
        this.alertService = alertService;
    }

    public String getName() {
        return name;
    }

    public Connection getConnection() {
        return connection;
    }

    public AlertService getAlertService() {
        return alertService;
    }

    public boolean connect() {
        return connection.connect();
    }

    public void disconnect() {
        connection.disconnect();
    }

    public boolean monitor(MedicalDevice device) {
        VitalSigns vitalSigns = device.readVitals();
        String payload = formatPayload(device, vitalSigns);

        boolean delivered = connection.send(payload);
        if (!delivered) {
            delivered = connection.send(payload);
        }

        Alert alert = alertService.evaluateAndStore(device.getPatient(), device.getId(), vitalSigns);
        displayReading(device, vitalSigns, delivered, alert);
        return delivered;
    }

    protected String formatPayload(MedicalDevice device, VitalSigns vitalSigns) {
        return device.getId() + "|" + device.getPatient().getId() + "|" + vitalSigns;
    }

    protected abstract void displayReading(MedicalDevice device, VitalSigns vitalSigns, boolean delivered, Alert alert);
}
