package hospital.device.adapters;

import hospital.core.Patient;
import hospital.core.VitalSigns;
import hospital.device.DeviceType;
import hospital.device.MedicalDevice;
import hospital.device.vendor.LegacyPulseOximeter;

public class PulseOximeterAdapter implements MedicalDevice {
    private final LegacyPulseOximeter oximeter;
    private final Patient patient;
    private final String id;

    public PulseOximeterAdapter(String id, LegacyPulseOximeter oximeter, Patient patient) {
        this.id = id;
        this.oximeter = oximeter;
        this.patient = patient;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getDisplayName() {
        return "Legacy Pulse Oximeter " + oximeter.getSerialNumber();
    }

    @Override
    public DeviceType getType() {
        return DeviceType.PULSE_OXIMETER;
    }

    @Override
    public Patient getPatient() {
        return patient;
    }

    @Override
    public VitalSigns readVitals() {
        if (!oximeter.checkSensor()) {
            return VitalSigns.of(-1, -1, -1, -1, "Sensor error");
        }
        int pulse = oximeter.readPulse();
        int spo2 = oximeter.readSpo2();
        return VitalSigns.of(pulse, -1, -1, spo2, null);
    }
}
