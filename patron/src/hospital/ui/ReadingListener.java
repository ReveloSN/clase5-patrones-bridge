package hospital.ui;

import hospital.bridge.MonitoringConsole;
import hospital.core.Alert;
import hospital.core.VitalSigns;
import hospital.device.MedicalDevice;

public interface ReadingListener {
    void onReading(MedicalDevice device, VitalSigns vitalSigns, boolean delivered, Alert alert, MonitoringConsole console);
}
