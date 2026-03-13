package hospital.ui;

import hospital.bridge.BluetoothConnection;
import hospital.bridge.Connection;
import hospital.bridge.ICUConsole;
import hospital.bridge.MonitoringConsole;
import hospital.bridge.NurseStationConsole;
import hospital.bridge.WifiConnection;
import hospital.bridge.WiredConnection;
import hospital.core.Alert;
import hospital.core.AlertPolicy;
import hospital.core.AlertService;
import hospital.core.CriticalCarePolicy;
import hospital.core.GeneralWardPolicy;
import hospital.core.Patient;
import hospital.device.DeviceRegistry;
import hospital.device.MedicalDevice;
import hospital.device.adapters.BloodPressureAdapter;
import hospital.device.adapters.ECGAdapter;
import hospital.device.adapters.PulseOximeterAdapter;
import hospital.device.vendor.LegacyPulseOximeter;
import hospital.device.vendor.SmartECGMonitor;
import hospital.device.vendor.VendorBloodPressureCuff;

import java.util.List;
import java.util.Scanner;

public class ConsoleUI {
    private final Scanner scanner = new Scanner(System.in);
    private DeviceRegistry registry;
    private MonitoringConsole console;

    public void start() {
        printBanner();
        registry = createRegistry();
        console = buildConsole(ConsoleType.NURSE, new WiredConnection());

        boolean running = true;
        while (running) {
            printStatus();
            printMenu();
            int choice = readInt("Select an option", 0, 7);
            switch (choice) {
                case 1 -> listDevices();
                case 2 -> configureConsole();
                case 3 -> toggleConnection();
                case 4 -> monitorSingleDevice();
                case 5 -> monitorAllDevicesOnce();
                case 6 -> monitorContinuous();
                case 7 -> showAlerts();
                case 0 -> running = false;
                default -> System.out.println("Unknown option.");
            }
        }
        System.out.println("Session closed. Stay safe.");
    }

    private void printBanner() {
        System.out.println("==============================================");
        System.out.println(" Hospital Monitoring Workshop (Adapter + Bridge)");
        System.out.println("==============================================");
    }

    private void printMenu() {
        System.out.println();
        System.out.println("1. List devices");
        System.out.println("2. Configure console and connection");
        System.out.println("3. Connect / Disconnect");
        System.out.println("4. Monitor one device");
        System.out.println("5. Monitor all devices once");
        System.out.println("6. Continuous monitoring");
        System.out.println("7. View alerts");
        System.out.println("0. Exit");
    }

    private void printStatus() {
        Connection connection = console.getConnection();
        String connectionState = connection.isConnected() ? "Connected" : "Disconnected";
        System.out.println();
        System.out.println("Console: " + console.getName());
        System.out.println("Policy: " + console.getAlertService().getPolicy().getName());
        System.out.println("Connection: " + connection.getName() + " (" + connectionState + ")");
    }

    private void listDevices() {
        List<MedicalDevice> devices = registry.getAll();
        System.out.println();
        System.out.println("ID   | Type           | Patient           | Device");
        System.out.println("-----+----------------+-------------------+-------------------------------");
        for (MedicalDevice device : devices) {
            System.out.printf("%-4s | %-14s | %-17s | %s%n",
                    device.getId(),
                    device.getType(),
                    device.getPatient().getName(),
                    device.getDisplayName());
        }
    }

    private void configureConsole() {
        ConsoleType type = readConsoleType();
        Connection connection = readConnectionType();
        if (console.getConnection().isConnected()) {
            console.disconnect();
        }
        console = buildConsole(type, connection);
        System.out.println("Console configured: " + console.getName() + " with " + connection.getName());
    }

    private void toggleConnection() {
        if (console.getConnection().isConnected()) {
            console.disconnect();
            System.out.println("Disconnected.");
        } else {
            boolean connected = console.connect();
            System.out.println(connected ? "Connected." : "Connection failed.");
        }
    }

    private void monitorSingleDevice() {
        String id = readText("Enter device ID");
        MedicalDevice device = registry.findById(id);
        if (device == null) {
            System.out.println("Device not found.");
            return;
        }
        console.monitor(device);
    }

    private void monitorAllDevicesOnce() {
        for (MedicalDevice device : registry.getAll()) {
            console.monitor(device);
        }
    }

    private void monitorContinuous() {
        int cycles = readInt("How many cycles", 1, 20);
        for (int i = 1; i <= cycles; i++) {
            System.out.println("--- Cycle " + i + " ---");
            monitorAllDevicesOnce();
        }
    }

    private void showAlerts() {
        List<Alert> alerts = console.getAlertService().getAlerts();
        if (alerts.isEmpty()) {
            System.out.println("No alerts recorded.");
            return;
        }
        System.out.println("Alerts:");
        for (Alert alert : alerts) {
            System.out.println(alert);
        }
    }

    private ConsoleType readConsoleType() {
        System.out.println();
        System.out.println("Console type:");
        System.out.println("1. Nurse Station");
        System.out.println("2. ICU");
        int choice = readInt("Select console", 1, 2);
        return choice == 2 ? ConsoleType.ICU : ConsoleType.NURSE;
    }

    private Connection readConnectionType() {
        System.out.println();
        System.out.println("Connection type:");
        System.out.println("1. Wired LAN");
        System.out.println("2. Hospital WiFi");
        System.out.println("3. Bluetooth LE");
        int choice = readInt("Select connection", 1, 3);
        if (choice == 2) {
            return new WifiConnection();
        }
        if (choice == 3) {
            return new BluetoothConnection();
        }
        return new WiredConnection();
    }

    private MonitoringConsole buildConsole(ConsoleType type, Connection connection) {
        AlertPolicy policy = type == ConsoleType.ICU ? new CriticalCarePolicy() : new GeneralWardPolicy();
        AlertService alertService = new AlertService(policy);
        return type == ConsoleType.ICU
                ? new ICUConsole(connection, alertService)
                : new NurseStationConsole(connection, alertService);
    }

    private DeviceRegistry createRegistry() {
        DeviceRegistry registry = new DeviceRegistry();

        Patient patientA = new Patient("P-1001", "Laura Rios", 67);
        Patient patientB = new Patient("P-1002", "Mateo Perez", 55);
        Patient patientC = new Patient("P-1003", "Sara Velasquez", 31);

        // Adapter pattern: wrap vendor devices to a common MedicalDevice interface.
        registry.register(new PulseOximeterAdapter("D-01", new LegacyPulseOximeter("OX-7742"), patientA));
        registry.register(new BloodPressureAdapter("D-02", new VendorBloodPressureCuff("BP-3391"), patientA));
        registry.register(new ECGAdapter("D-03", new SmartECGMonitor("ECG-42:11:AB"), patientB));
        registry.register(new PulseOximeterAdapter("D-04", new LegacyPulseOximeter("OX-6630"), patientC));
        registry.register(new BloodPressureAdapter("D-05", new VendorBloodPressureCuff("BP-1198"), patientC));

        return registry;
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt + " [" + min + "-" + max + "]: ");
            String value = scanner.nextLine().trim();
            try {
                int parsed = Integer.parseInt(value);
                if (parsed >= min && parsed <= max) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {
                // Keep asking
            }
            System.out.println("Please enter a valid number.");
        }
    }

    private String readText(String prompt) {
        System.out.print(prompt + ": ");
        return scanner.nextLine().trim();
    }

    private enum ConsoleType {
        NURSE,
        ICU
    }
}
