package hospital.core;

public interface AlertPolicy {
    AlertResult evaluate(Patient patient, VitalSigns vitalSigns);
    String getName();
}
