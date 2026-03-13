package hospital.ui;

import hospital.bridge.BluetoothConnection;
import hospital.bridge.Connection;
import hospital.bridge.MonitoringConsole;
import hospital.bridge.WifiConnection;
import hospital.bridge.WiredConnection;
import hospital.core.Alert;
import hospital.core.AlertPolicy;
import hospital.core.AlertService;
import hospital.core.CriticalCarePolicy;
import hospital.core.GeneralWardPolicy;
import hospital.core.Patient;
import hospital.core.VitalSigns;
import hospital.device.DeviceRegistry;
import hospital.device.MedicalDevice;
import hospital.device.adapters.BloodPressureAdapter;
import hospital.device.adapters.ECGAdapter;
import hospital.device.adapters.PulseOximeterAdapter;
import hospital.device.vendor.LegacyPulseOximeter;
import hospital.device.vendor.SmartECGMonitor;
import hospital.device.vendor.VendorBloodPressureCuff;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDateTime;

public class SwingUI {
    private static final Color BG = new Color(245, 247, 250);
    private static final Color PANEL = new Color(255, 255, 255);
    private static final Color ACCENT = new Color(33, 120, 186);
    private static final Color TEXT = new Color(32, 36, 40);

    private JFrame frame;
    private DeviceRegistry registry;
    private UIMonitoringConsole console;
    private DeviceTableModel deviceTableModel;
    private AlertListModel alertListModel;
    private JTable deviceTable;
    private JTextArea logArea;
    private JLabel connectionLabel;
    private JLabel policyLabel;
    private JComboBox<ConsoleType> consoleTypeCombo;
    private JComboBox<ConnectionType> connectionCombo;
    private JToggleButton autoMonitorToggle;
    private JSpinner cyclesSpinner;
    private JSpinner intervalSpinner;
    private JLabel autoStatusLabel;
    private Timer autoTimer;
    private int remainingCycles;

    public void start() {
        SwingUtilities.invokeLater(() -> {
            initLookAndFeel();
            registry = createRegistry();
            console = buildConsole(ConsoleType.NURSE, ConnectionType.WIRED);
            buildFrame();
            updateStatus();
        });
    }

    private void initLookAndFeel() {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception ignored) {
            // Keep default.
        }
        Font uiFont = new Font("Segoe UI", Font.PLAIN, 13);
        UIManager.getDefaults().forEach((k, v) -> {
            if (v instanceof Font) {
                UIManager.put(k, uiFont);
            }
        });
    }

    private void buildFrame() {
        frame = new JFrame("Hospital Monitoring Workshop - Adapter + Bridge");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(1100, 720));
        frame.getContentPane().setBackground(BG);
        frame.setLayout(new BorderLayout());

        frame.add(buildHeader(), BorderLayout.NORTH);
        frame.add(buildCenter(), BorderLayout.CENTER);
        frame.add(buildAlertsPanel(), BorderLayout.SOUTH);

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(new EmptyBorder(16, 20, 10, 20));
        header.setBackground(BG);

        JLabel title = new JLabel("Hospital Monitoring");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(TEXT);

        JLabel subtitle = new JLabel("Adapter + Bridge patterns applied to medical device monitoring");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(new Color(88, 96, 105));

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setBackground(BG);
        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(subtitle);

        JPanel statusBox = new JPanel();
        statusBox.setLayout(new BoxLayout(statusBox, BoxLayout.Y_AXIS));
        statusBox.setBackground(BG);
        connectionLabel = new JLabel("Connection: --");
        policyLabel = new JLabel("Policy: --");
        connectionLabel.setForeground(TEXT);
        policyLabel.setForeground(TEXT);
        statusBox.add(connectionLabel);
        statusBox.add(Box.createVerticalStrut(4));
        statusBox.add(policyLabel);

        header.add(titleBox, BorderLayout.WEST);
        header.add(statusBox, BorderLayout.EAST);
        return header;
    }

    private JPanel buildCenter() {
        JPanel center = new JPanel(new BorderLayout(16, 16));
        center.setBackground(BG);
        center.setBorder(new EmptyBorder(0, 20, 12, 20));

        center.add(buildDevicePanel(), BorderLayout.WEST);
        center.add(buildMonitorPanel(), BorderLayout.CENTER);
        return center;
    }

    private JPanel buildDevicePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 228, 234)),
                new EmptyBorder(12, 12, 12, 12)
        ));
        panel.setPreferredSize(new Dimension(420, 0));

        JLabel title = new JLabel("Registered Devices");
        title.setFont(new Font("Segoe UI", Font.BOLD, 14));
        title.setForeground(TEXT);

        deviceTableModel = new DeviceTableModel(registry.getAll());
        deviceTable = new JTable(deviceTableModel);
        deviceTable.setRowHeight(24);
        deviceTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        deviceTable.setShowHorizontalLines(false);
        deviceTable.setShowVerticalLines(false);
        deviceTable.getTableHeader().setReorderingAllowed(false);

        JScrollPane scroll = new JScrollPane(deviceTable);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(228, 232, 236)));

        panel.add(title, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildMonitorPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(BG);

        panel.add(buildControlPanel(), BorderLayout.NORTH);
        panel.add(buildLogPanel(), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildControlPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 228, 234)),
                new EmptyBorder(12, 12, 12, 12)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;

        consoleTypeCombo = new JComboBox<>(ConsoleType.values());
        connectionCombo = new JComboBox<>(ConnectionType.values());
        JButton applyButton = createButton("Apply Configuration", ACCENT);
        applyButton.addActionListener(e -> applyConfiguration());

        JButton connectButton = createButton("Connect / Disconnect", new Color(55, 132, 89));
        connectButton.addActionListener(e -> toggleConnection());

        JButton monitorSelected = createButton("Monitor Selected", new Color(82, 114, 204));
        monitorSelected.addActionListener(e -> monitorSelectedDevice());

        JButton monitorAll = createButton("Monitor All", new Color(82, 114, 204));
        monitorAll.addActionListener(e -> monitorAllDevicesOnce());

        autoMonitorToggle = new JToggleButton("Auto Monitor");
        autoMonitorToggle.addActionListener(e -> toggleAutoMonitor());

        cyclesSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 20, 1));
        intervalSpinner = new JSpinner(new SpinnerNumberModel(2, 1, 10, 1));
        autoStatusLabel = new JLabel("Idle");
        autoStatusLabel.setForeground(new Color(94, 103, 112));

        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Console:"), gbc);
        gbc.gridx = 1;
        panel.add(consoleTypeCombo, gbc);
        gbc.gridx = 2;
        panel.add(new JLabel("Connection:"), gbc);
        gbc.gridx = 3;
        panel.add(connectionCombo, gbc);
        gbc.gridx = 4;
        panel.add(applyButton, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(connectButton, gbc);
        gbc.gridx = 1;
        panel.add(monitorSelected, gbc);
        gbc.gridx = 2;
        panel.add(monitorAll, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        panel.add(autoMonitorToggle, gbc);
        gbc.gridx = 1;
        panel.add(new JLabel("Cycles:"), gbc);
        gbc.gridx = 2;
        panel.add(cyclesSpinner, gbc);
        gbc.gridx = 3;
        panel.add(new JLabel("Interval (s):"), gbc);
        gbc.gridx = 4;
        panel.add(intervalSpinner, gbc);
        gbc.gridx = 5;
        panel.add(autoStatusLabel, gbc);

        return panel;
    }

    private JPanel buildLogPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 228, 234)),
                new EmptyBorder(10, 10, 10, 10)
        ));

        JLabel title = new JLabel("Live Readings");
        title.setFont(new Font("Segoe UI", Font.BOLD, 14));
        title.setForeground(TEXT);

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setBackground(new Color(250, 251, 252));
        logArea.setBorder(new EmptyBorder(8, 8, 8, 8));

        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(228, 232, 236)));

        panel.add(title, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildAlertsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 228, 234)),
                new EmptyBorder(10, 20, 12, 20)
        ));

        JLabel title = new JLabel("Alerts");
        title.setFont(new Font("Segoe UI", Font.BOLD, 14));
        title.setForeground(TEXT);

        alertListModel = new AlertListModel();
        JList<Alert> alertList = new JList<>(alertListModel);
        alertList.setCellRenderer(new AlertCellRenderer());

        JScrollPane scroll = new JScrollPane(alertList);
        scroll.setPreferredSize(new Dimension(0, 160));
        scroll.setBorder(BorderFactory.createLineBorder(new Color(228, 232, 236)));

        panel.add(title, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JButton createButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        return button;
    }

    private void updateStatus() {
        String connectionState = console.getConnection().isConnected() ? "Connected" : "Disconnected";
        connectionLabel.setText("Connection: " + console.getConnection().getName() + " (" + connectionState + ")");
        policyLabel.setText("Policy: " + console.getAlertService().getPolicy().getName());
    }

    private void applyConfiguration() {
        ConsoleType consoleType = (ConsoleType) consoleTypeCombo.getSelectedItem();
        ConnectionType connectionType = (ConnectionType) connectionCombo.getSelectedItem();
        if (consoleType == null || connectionType == null) {
            return;
        }
        if (autoTimer != null && autoTimer.isRunning()) {
            autoTimer.stop();
            autoMonitorToggle.setSelected(false);
            autoStatusLabel.setText("Idle");
        }
        if (console.getConnection().isConnected()) {
            console.disconnect();
        }
        console = buildConsole(consoleType, connectionType);
        alertListModel.clear();
        updateStatus();
        appendLog("[" + LocalDateTime.now() + "] Console configured: " + console.getName());
    }

    private void toggleConnection() {
        if (console.getConnection().isConnected()) {
            console.disconnect();
            appendLog("Disconnected from " + console.getConnection().getName());
        } else {
            boolean connected = console.connect();
            appendLog(connected ? "Connected to " + console.getConnection().getName() : "Connection failed");
        }
        updateStatus();
    }

    private void monitorSelectedDevice() {
        int selectedRow = deviceTable.getSelectedRow();
        MedicalDevice device = deviceTableModel.getDeviceAt(selectedRow);
        if (device == null) {
            JOptionPane.showMessageDialog(frame, "Select a device to monitor.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        console.monitor(device);
    }

    private void monitorAllDevicesOnce() {
        for (MedicalDevice device : registry.getAll()) {
            console.monitor(device);
        }
    }

    private void toggleAutoMonitor() {
        if (autoMonitorToggle.isSelected()) {
            remainingCycles = (Integer) cyclesSpinner.getValue();
            int intervalSeconds = (Integer) intervalSpinner.getValue();
            autoStatusLabel.setText("Running (" + remainingCycles + " left)");
            autoTimer = new Timer(intervalSeconds * 1000, e -> {
                monitorAllDevicesOnce();
                remainingCycles--;
                autoStatusLabel.setText(remainingCycles > 0 ? "Running (" + remainingCycles + " left)" : "Done");
                if (remainingCycles <= 0) {
                    autoTimer.stop();
                    autoMonitorToggle.setSelected(false);
                }
            });
            autoTimer.start();
        } else if (autoTimer != null) {
            autoTimer.stop();
            autoStatusLabel.setText("Idle");
        }
    }

    private void appendLog(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(message + System.lineSeparator());
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    private UIMonitoringConsole buildConsole(ConsoleType type, ConnectionType connectionType) {
        Connection connection = switch (connectionType) {
            case WIFI -> new WifiConnection();
            case BLUETOOTH -> new BluetoothConnection();
            default -> new WiredConnection();
        };
        AlertPolicy policy = type == ConsoleType.ICU ? new CriticalCarePolicy() : new GeneralWardPolicy();
        AlertService alertService = new AlertService(policy);
        return new UIMonitoringConsole(type.getLabel(), connection, alertService, this::handleReading);
    }

    private void handleReading(MedicalDevice device, VitalSigns vitalSigns, boolean delivered, Alert alert, MonitoringConsole source) {
        String status = delivered ? "DELIVERED" : "FAILED";
        String line = "[" + source.getName() + "] " + device.getPatient().getName()
                + " - " + vitalSigns + " (" + status + ")";
        if (alert != null) {
            line += " ALERT: " + alert.getLevel() + " - " + alert.getMessage();
            alertListModel.add(alert);
        }
        appendLog(line);
    }

    private DeviceRegistry createRegistry() {
        DeviceRegistry registry = new DeviceRegistry();

        Patient patientA = new Patient("P-1001", "Laura Rios", 67);
        Patient patientB = new Patient("P-1002", "Mateo Perez", 55);
        Patient patientC = new Patient("P-1003", "Sara Velasquez", 31);

        registry.register(new PulseOximeterAdapter("D-01", new LegacyPulseOximeter("OX-7742"), patientA));
        registry.register(new BloodPressureAdapter("D-02", new VendorBloodPressureCuff("BP-3391"), patientA));
        registry.register(new ECGAdapter("D-03", new SmartECGMonitor("ECG-42:11:AB"), patientB));
        registry.register(new PulseOximeterAdapter("D-04", new LegacyPulseOximeter("OX-6630"), patientC));
        registry.register(new BloodPressureAdapter("D-05", new VendorBloodPressureCuff("BP-1198"), patientC));

        return registry;
    }

    private enum ConsoleType {
        NURSE("Nurse Station Console"),
        ICU("ICU Console");

        private final String label;

        ConsoleType(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private enum ConnectionType {
        WIRED("Wired LAN"),
        WIFI("Hospital WiFi"),
        BLUETOOTH("Bluetooth LE");

        private final String label;

        ConnectionType(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
