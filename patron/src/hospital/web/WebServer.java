package hospital.web;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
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
import hospital.ui.UIMonitoringConsole;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WebServer {
    private static final int MAX_LOGS = 200;
    private static final int MAX_ALERTS = 100;

    private final int port;
    private final Path webRoot;
    private final ExecutorService executor = Executors.newFixedThreadPool(8);

    private DeviceRegistry registry;
    private UIMonitoringConsole console;
    private ConsoleType consoleType = ConsoleType.NURSE;
    private ConnectionType connectionType = ConnectionType.WIRED;

    private final Object lock = new Object();
    private long logSeq = 0;
    private long alertSeq = 0;
    private final Deque<LogEntry> logs = new ArrayDeque<>();
    private final Deque<AlertEntry> alerts = new ArrayDeque<>();

    public WebServer(int port) {
        this.port = port;
        this.webRoot = Path.of("web").toAbsolutePath().normalize();
    }

    public void start() {
        registry = createRegistry();
        console = buildConsole(consoleType, connectionType);

        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
            server.createContext("/", new StaticHandler());
            server.createContext("/api/devices", this::handleDevices);
            server.createContext("/api/status", this::handleStatus);
            server.createContext("/api/config", this::handleConfig);
            server.createContext("/api/connect", this::handleConnect);
            server.createContext("/api/monitor", this::handleMonitor);
            server.createContext("/api/logs", this::handleLogs);
            server.createContext("/api/alerts", this::handleAlerts);
            server.setExecutor(executor);
            server.start();
            System.out.println("Web UI running at http://localhost:" + port);
            System.out.println("Web root: " + webRoot);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to start web server", e);
        }
    }

    private void handleDevices(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange);
            return;
        }
        StringBuilder json = new StringBuilder();
        json.append("{\"devices\":[");
        List<MedicalDevice> devices = registry.getAll();
        for (int i = 0; i < devices.size(); i++) {
            MedicalDevice device = devices.get(i);
            if (i > 0) json.append(",");
            json.append("{")
                    .append("\"id\":\"").append(escape(device.getId())).append("\",")
                    .append("\"type\":\"").append(escape(device.getType().name())).append("\",")
                    .append("\"patient\":\"").append(escape(device.getPatient().getName())).append("\",")
                    .append("\"device\":\"").append(escape(device.getDisplayName())).append("\"")
                    .append("}");
        }
        json.append("]}");
        sendJson(exchange, json.toString());
    }

    private void handleStatus(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange);
            return;
        }
        String json = "{"
                + "\"console\":\"" + escape(console.getName()) + "\","
                + "\"policy\":\"" + escape(console.getAlertService().getPolicy().getName()) + "\","
                + "\"connection\":\"" + escape(console.getConnection().getName()) + "\","
                + "\"connected\":" + console.getConnection().isConnected() + ","
                + "\"consoleType\":\"" + consoleType.name() + "\","
                + "\"connectionType\":\"" + connectionType.name() + "\""
                + "}";
        sendJson(exchange, json);
    }

    private void handleConfig(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange);
            return;
        }
        Map<String, String> params = parseParams(exchange);
        ConsoleType newConsole = ConsoleType.from(params.get("consoleType"));
        ConnectionType newConnection = ConnectionType.from(params.get("connectionType"));
        if (newConsole == null || newConnection == null) {
            sendBadRequest(exchange, "Invalid consoleType or connectionType");
            return;
        }
        if (console.getConnection().isConnected()) {
            console.disconnect();
        }
        consoleType = newConsole;
        connectionType = newConnection;
        console = buildConsole(consoleType, connectionType);
        synchronized (lock) {
            logs.clear();
            alerts.clear();
        }
        sendJson(exchange, "{\"ok\":true}");
    }

    private void handleConnect(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange);
            return;
        }
        Map<String, String> params = parseParams(exchange);
        String action = params.getOrDefault("action", "toggle");
        boolean connected;
        if ("connect".equalsIgnoreCase(action)) {
            connected = console.connect();
        } else if ("disconnect".equalsIgnoreCase(action)) {
            console.disconnect();
            connected = false;
        } else {
            if (console.getConnection().isConnected()) {
                console.disconnect();
                connected = false;
            } else {
                connected = console.connect();
            }
        }
        sendJson(exchange, "{\"connected\":" + connected + "}");
    }

    private void handleMonitor(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange);
            return;
        }
        Map<String, String> params = parseParams(exchange);
        String mode = params.getOrDefault("mode", "single");
        if ("all".equalsIgnoreCase(mode)) {
            for (MedicalDevice device : registry.getAll()) {
                console.monitor(device);
            }
            sendJson(exchange, "{\"ok\":true}");
            return;
        }
        String deviceId = params.get("deviceId");
        if (deviceId == null || deviceId.isBlank()) {
            sendBadRequest(exchange, "deviceId required");
            return;
        }
        MedicalDevice device = registry.findById(deviceId);
        if (device == null) {
            sendBadRequest(exchange, "device not found");
            return;
        }
        console.monitor(device);
        sendJson(exchange, "{\"ok\":true}");
    }

    private void handleLogs(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange);
            return;
        }
        Map<String, String> params = parseQuery(exchange.getRequestURI().getRawQuery());
        long since = parseLong(params.get("since"), 0);
        StringBuilder json = new StringBuilder();
        json.append("{\"entries\":[");
        long lastId = since;
        synchronized (lock) {
            boolean first = true;
            for (LogEntry entry : logs) {
                if (entry.id() <= since) {
                    continue;
                }
                if (!first) json.append(",");
                first = false;
                json.append("{\"id\":").append(entry.id())
                        .append(",\"message\":\"").append(escape(entry.message())).append("\"}");
                lastId = entry.id();
            }
        }
        json.append("],\"lastId\":").append(lastId).append("}");
        sendJson(exchange, json.toString());
    }

    private void handleAlerts(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange);
            return;
        }
        Map<String, String> params = parseQuery(exchange.getRequestURI().getRawQuery());
        long since = parseLong(params.get("since"), 0);
        StringBuilder json = new StringBuilder();
        json.append("{\"alerts\":[");
        long lastId = since;
        synchronized (lock) {
            boolean first = true;
            for (AlertEntry entry : alerts) {
                if (entry.id() <= since) {
                    continue;
                }
                if (!first) json.append(",");
                first = false;
                json.append("{\"id\":").append(entry.id())
                        .append(",\"level\":\"").append(escape(entry.level())).append("\"")
                        .append(",\"message\":\"").append(escape(entry.message())).append("\"")
                        .append(",\"timestamp\":\"").append(escape(entry.timestamp())).append("\"}")
                        .append("");
                lastId = entry.id();
            }
        }
        json.append("],\"lastId\":").append(lastId).append("}");
        sendJson(exchange, json.toString());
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
        String line = "[" + LocalDateTime.now() + "] "
                + source.getName() + " | " + device.getPatient().getName()
                + " | " + vitalSigns + " | " + status;
        synchronized (lock) {
            logs.addLast(new LogEntry(++logSeq, line));
            trimDeque(logs, MAX_LOGS);
            if (alert != null) {
                String alertMsg = device.getPatient().getName() + " - " + alert.getLevel() + ": " + alert.getMessage();
                alerts.addLast(new AlertEntry(++alertSeq, alert.getLevel().name(), alertMsg, alert.getTimestamp().toString()));
                trimDeque(alerts, MAX_ALERTS);
            }
        }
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

    private void sendJson(HttpExchange exchange, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private void sendBadRequest(HttpExchange exchange, String message) throws IOException {
        byte[] bytes = ("{\"error\":\"" + escape(message) + "\"}").getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(400, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private void sendMethodNotAllowed(HttpExchange exchange) throws IOException {
        exchange.sendResponseHeaders(405, -1);
        exchange.close();
    }

    private class StaticHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }
            String path = exchange.getRequestURI().getPath();
            if (path == null || "/".equals(path)) {
                path = "/index.html";
            }
            Path file = webRoot.resolve(path.substring(1)).normalize();
            if (!file.startsWith(webRoot)) {
                exchange.sendResponseHeaders(403, -1);
                exchange.close();
                return;
            }
            if (!Files.exists(file) || Files.isDirectory(file)) {
                exchange.sendResponseHeaders(404, -1);
                exchange.close();
                return;
            }
            byte[] bytes = Files.readAllBytes(file);
            Headers headers = exchange.getResponseHeaders();
            headers.set("Content-Type", contentType(file));
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        }
    }

    private String contentType(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css")) return "text/css; charset=utf-8";
        if (name.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }

    private Map<String, String> parseParams(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseQuery(exchange.getRequestURI().getRawQuery());
        String body = readBody(exchange.getRequestBody());
        if (!body.isBlank()) {
            params.putAll(parseQuery(body));
        }
        return params;
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> params = new HashMap<>();
        if (query == null || query.isBlank()) {
            return params;
        }
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf('=');
            if (idx <= 0) {
                continue;
            }
            String key = urlDecode(pair.substring(0, idx));
            String value = urlDecode(pair.substring(idx + 1));
            params.put(key, value);
        }
        return params;
    }

    private String readBody(InputStream inputStream) throws IOException {
        if (inputStream == null) return "";
        return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
    }

    private String urlDecode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private long parseLong(String value, long fallback) {
        if (value == null) return fallback;
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private <T> void trimDeque(Deque<T> deque, int max) {
        while (deque.size() > max) {
            deque.removeFirst();
        }
    }

    private String escape(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    private record LogEntry(long id, String message) {}
    private record AlertEntry(long id, String level, String message, String timestamp) {}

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

        public static ConsoleType from(String value) {
            if (value == null) return null;
            for (ConsoleType type : values()) {
                if (type.name().equalsIgnoreCase(value) || type.label.equalsIgnoreCase(value)) {
                    return type;
                }
            }
            return null;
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

        public static ConnectionType from(String value) {
            if (value == null) return null;
            for (ConnectionType type : values()) {
                if (type.name().equalsIgnoreCase(value) || type.label.equalsIgnoreCase(value)) {
                    return type;
                }
            }
            return null;
        }
    }
}
