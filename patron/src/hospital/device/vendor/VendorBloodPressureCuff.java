package hospital.device.vendor;

import java.util.Random;

public class VendorBloodPressureCuff {
    private final String deviceCode;
    private final Random random = new Random();

    public VendorBloodPressureCuff(String deviceCode) {
        this.deviceCode = deviceCode;
    }

    public String getDeviceCode() {
        return deviceCode;
    }

    public BPReading inflateAndMeasure() {
        int systolic = 118 + random.nextInt(20) - 10;
        int diastolic = 76 + random.nextInt(14) - 7;
        if (random.nextDouble() < 0.06) {
            systolic += 40;
            diastolic += 20;
        }
        return new BPReading(systolic, diastolic);
    }

    public static class BPReading {
        private final int systolic;
        private final int diastolic;

        public BPReading(int systolic, int diastolic) {
            this.systolic = systolic;
            this.diastolic = diastolic;
        }

        public int getSystolic() {
            return systolic;
        }

        public int getDiastolic() {
            return diastolic;
        }
    }
}
