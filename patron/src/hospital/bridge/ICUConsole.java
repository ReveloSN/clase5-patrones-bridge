package hospital.bridge;

import hospital.core.Alert;
import hospital.core.AlertService;
import hospital.core.VitalSigns;
import hospital.device.MedicalDevice;

public class ICUConsole extends MonitoringConsole {
    public ICUConsole(Connection connection, AlertService alertService) {
        super("ICU Console", connection, alertService);
    }

    @Override
    protected void displayReading(MedicalDevice device, VitalSigns vitalSigns, boolean delivered, Alert alert) {
        String status = delivered ? "STREAMED" : "RETRY-FAILED";
        String line = "[ICU] " + device.getPatient().getName() + " - " + vitalSigns + " [" + status + "]";
        if (alert != null) {
            line += " ALERT: " + alert.getLevel() + " - " + alert.getMessage();
        }
        System.out.println(line);
    }
}
