package hospital.bridge;

import hospital.core.Alert;
import hospital.core.AlertService;
import hospital.core.VitalSigns;
import hospital.device.MedicalDevice;

public class NurseStationConsole extends MonitoringConsole {
    public NurseStationConsole(Connection connection, AlertService alertService) {
        super("Nurse Station Console", connection, alertService);
    }

    @Override
    protected void displayReading(MedicalDevice device, VitalSigns vitalSigns, boolean delivered, Alert alert) {
        String status = delivered ? "SENT" : "FAILED";
        String line = "[NURSE] " + device.getPatient().getName() + " - " + vitalSigns + " [" + status + "]";
        if (alert != null) {
            line += " ALERT: " + alert.getLevel() + " - " + alert.getMessage();
        }
        System.out.println(line);
    }
}
