package hospital.ui;

import hospital.bridge.Connection;
import hospital.bridge.MonitoringConsole;
import hospital.core.Alert;
import hospital.core.AlertService;
import hospital.core.VitalSigns;
import hospital.device.MedicalDevice;

public class UIMonitoringConsole extends MonitoringConsole {
    private final ReadingListener listener;

    public UIMonitoringConsole(String name, Connection connection, AlertService alertService, ReadingListener listener) {
        super(name, connection, alertService);
        this.listener = listener;
    }

    @Override
    protected void displayReading(MedicalDevice device, VitalSigns vitalSigns, boolean delivered, Alert alert) {
        if (listener != null) {
            listener.onReading(device, vitalSigns, delivered, alert, this);
        }
    }
}
