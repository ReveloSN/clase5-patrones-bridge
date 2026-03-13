package hospital.core;

import java.util.ArrayList;
import java.util.List;

public class CriticalCarePolicy implements AlertPolicy {
    private static final int HR_WARN_LOW = 55;
    private static final int HR_WARN_HIGH = 105;
    private static final int HR_CRIT_LOW = 45;
    private static final int HR_CRIT_HIGH = 125;

    private static final int SYS_WARN_LOW = 95;
    private static final int SYS_WARN_HIGH = 135;
    private static final int SYS_CRIT_LOW = 85;
    private static final int SYS_CRIT_HIGH = 170;

    private static final int DIA_WARN_HIGH = 85;
    private static final int DIA_CRIT_HIGH = 110;

    private static final int SPO2_WARN = 95;
    private static final int SPO2_CRIT = 90;

    @Override
    public AlertResult evaluate(Patient patient, VitalSigns vitalSigns) {
        List<String> warnings = new ArrayList<>();
        List<String> critical = new ArrayList<>();

        if (vitalSigns.hasHeartRate()) {
            int hr = vitalSigns.getHeartRate();
            if (hr < HR_CRIT_LOW || hr > HR_CRIT_HIGH) {
                critical.add("heart rate " + hr + " bpm");
            } else if (hr < HR_WARN_LOW || hr > HR_WARN_HIGH) {
                warnings.add("heart rate " + hr + " bpm");
            }
        }

        if (vitalSigns.hasBloodPressure()) {
            int sys = vitalSigns.getSystolic();
            int dia = vitalSigns.getDiastolic();
            if (sys < SYS_CRIT_LOW || sys > SYS_CRIT_HIGH || dia > DIA_CRIT_HIGH) {
                critical.add("blood pressure " + sys + "/" + dia);
            } else if (sys < SYS_WARN_LOW || sys > SYS_WARN_HIGH || dia > DIA_WARN_HIGH) {
                warnings.add("blood pressure " + sys + "/" + dia);
            }
        }

        if (vitalSigns.hasSpo2()) {
            int spo2 = vitalSigns.getSpo2();
            if (spo2 < SPO2_CRIT) {
                critical.add("SpO2 " + spo2 + "%");
            } else if (spo2 < SPO2_WARN) {
                warnings.add("SpO2 " + spo2 + "%");
            }
        }

        if (vitalSigns.hasRhythm()) {
            String rhythm = vitalSigns.getEcgRhythm();
            if ("VT".equalsIgnoreCase(rhythm) || "VF".equalsIgnoreCase(rhythm) || "ASYSTOLE".equalsIgnoreCase(rhythm)) {
                critical.add("ECG rhythm " + rhythm);
            } else if ("AFIB".equalsIgnoreCase(rhythm) || "PVC".equalsIgnoreCase(rhythm)) {
                warnings.add("ECG rhythm " + rhythm);
            }
        }

        if (!critical.isEmpty()) {
            return new AlertResult(AlertLevel.CRITICAL, String.join(", ", critical));
        }
        if (!warnings.isEmpty()) {
            return new AlertResult(AlertLevel.WARNING, String.join(", ", warnings));
        }
        return new AlertResult(AlertLevel.NORMAL, "Vitals stable");
    }

    @Override
    public String getName() {
        return "Critical Care Policy";
    }
}
