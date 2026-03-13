package hospital.device.vendor;

import java.util.Random;

public class SmartECGMonitor {
    private final String macAddress;
    private final Random random = new Random();

    public SmartECGMonitor(String macAddress) {
        this.macAddress = macAddress;
    }

    public String getMacAddress() {
        return macAddress;
    }

    public int getHeartRate() {
        int base = 70 + random.nextInt(20) - 10;
        if (random.nextDouble() < 0.04) {
            base += 60;
        }
        return Math.max(30, base);
    }

    public String sampleRhythm() {
        double roll = random.nextDouble();
        if (roll < 0.03) {
            return "VT";
        }
        if (roll < 0.08) {
            return "AFIB";
        }
        if (roll < 0.10) {
            return "PVC";
        }
        return "NSR";
    }
}
