package hospital.device.vendor;

import java.util.Random;

public class LegacyPulseOximeter {
    private final String serialNumber;
    private final Random random = new Random();

    public LegacyPulseOximeter(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public boolean checkSensor() {
        return random.nextDouble() > 0.02;
    }

    public int readPulse() {
        int base = 72 + random.nextInt(15) - 7;
        if (random.nextDouble() < 0.05) {
            base += 40;
        }
        return Math.max(35, base);
    }

    public int readSpo2() {
        int base = 97 + random.nextInt(3);
        if (random.nextDouble() < 0.07) {
            base -= 8;
        }
        return Math.max(82, Math.min(100, base));
    }
}
