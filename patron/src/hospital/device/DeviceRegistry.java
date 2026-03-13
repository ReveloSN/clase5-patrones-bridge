package hospital.device;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DeviceRegistry {
    private final List<MedicalDevice> devices = new ArrayList<>();

    public void register(MedicalDevice device) {
        devices.add(device);
    }

    public List<MedicalDevice> getAll() {
        return Collections.unmodifiableList(devices);
    }

    public MedicalDevice findById(String id) {
        for (MedicalDevice device : devices) {
            if (device.getId().equalsIgnoreCase(id)) {
                return device;
            }
        }
        return null;
    }
}
