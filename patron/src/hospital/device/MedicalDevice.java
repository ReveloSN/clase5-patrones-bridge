package hospital.device;

import hospital.core.Patient;
import hospital.core.VitalSigns;

public interface MedicalDevice {
    String getId();
    String getDisplayName();
    DeviceType getType();
    Patient getPatient();
    VitalSigns readVitals();
}
