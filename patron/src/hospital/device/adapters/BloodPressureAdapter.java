package hospital.device.adapters;

import hospital.core.Patient;
import hospital.core.VitalSigns;
import hospital.device.DeviceType;
import hospital.device.MedicalDevice;
import hospital.device.vendor.VendorBloodPressureCuff;

public class BloodPressureAdapter implements MedicalDevice {
    private final VendorBloodPressureCuff cuff;
    private final Patient patient;
    private final String id;

    public BloodPressureAdapter(String id, VendorBloodPressureCuff cuff, Patient patient) {
        this.id = id;
        this.cuff = cuff;
        this.patient = patient;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getDisplayName() {
        return "Vendor BP Cuff " + cuff.getDeviceCode();
    }

    @Override
    public DeviceType getType() {
        return DeviceType.BLOOD_PRESSURE;
    }

    @Override
    public Patient getPatient() {
        return patient;
    }

    @Override
    public VitalSigns readVitals() {
        VendorBloodPressureCuff.BPReading reading = cuff.inflateAndMeasure();
        return VitalSigns.of(-1, reading.getSystolic(), reading.getDiastolic(), -1, null);
    }
}
