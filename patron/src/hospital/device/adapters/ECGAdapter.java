package hospital.device.adapters;

import hospital.core.Patient;
import hospital.core.VitalSigns;
import hospital.device.DeviceType;
import hospital.device.MedicalDevice;
import hospital.device.vendor.SmartECGMonitor;

public class ECGAdapter implements MedicalDevice {
    private final SmartECGMonitor ecgMonitor;
    private final Patient patient;
    private final String id;

    public ECGAdapter(String id, SmartECGMonitor ecgMonitor, Patient patient) {
        this.id = id;
        this.ecgMonitor = ecgMonitor;
        this.patient = patient;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getDisplayName() {
        return "Smart ECG " + ecgMonitor.getMacAddress();
    }

    @Override
    public DeviceType getType() {
        return DeviceType.ECG;
    }

    @Override
    public Patient getPatient() {
        return patient;
    }

    @Override
    public VitalSigns readVitals() {
        int hr = ecgMonitor.getHeartRate();
        String rhythm = ecgMonitor.sampleRhythm();
        return VitalSigns.of(hr, -1, -1, -1, rhythm);
    }
}
