package hospital.core;

public class VitalSigns {
    private final int heartRate;
    private final int systolic;
    private final int diastolic;
    private final int spo2;
    private final String ecgRhythm;

    private VitalSigns(int heartRate, int systolic, int diastolic, int spo2, String ecgRhythm) {
        this.heartRate = heartRate;
        this.systolic = systolic;
        this.diastolic = diastolic;
        this.spo2 = spo2;
        this.ecgRhythm = ecgRhythm;
    }

    public static VitalSigns of(int heartRate, int systolic, int diastolic, int spo2, String ecgRhythm) {
        return new VitalSigns(heartRate, systolic, diastolic, spo2, ecgRhythm);
    }

    public int getHeartRate() {
        return heartRate;
    }

    public int getSystolic() {
        return systolic;
    }

    public int getDiastolic() {
        return diastolic;
    }

    public int getSpo2() {
        return spo2;
    }

    public String getEcgRhythm() {
        return ecgRhythm;
    }

    public boolean hasHeartRate() {
        return heartRate > 0;
    }

    public boolean hasBloodPressure() {
        return systolic > 0 && diastolic > 0;
    }

    public boolean hasSpo2() {
        return spo2 > 0;
    }

    public boolean hasRhythm() {
        return ecgRhythm != null && !ecgRhythm.isBlank();
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        if (hasHeartRate()) {
            sb.append("HR ").append(heartRate).append(" bpm");
        }
        if (hasBloodPressure()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append("BP ").append(systolic).append("/").append(diastolic).append(" mmHg");
        }
        if (hasSpo2()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append("SpO2 ").append(spo2).append("%");
        }
        if (hasRhythm()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append("ECG ").append(ecgRhythm);
        }
        return sb.length() == 0 ? "No data" : sb.toString();
    }
}
