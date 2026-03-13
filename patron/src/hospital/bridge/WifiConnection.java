package hospital.bridge;

import java.util.Random;

public class WifiConnection implements Connection {
    private final Random random = new Random();
    private boolean connected;
    private int signalStrength = 80;

    @Override
    public String getName() {
        return "Hospital WiFi";
    }

    public void adjustSignal(int delta) {
        signalStrength = Math.max(30, Math.min(100, signalStrength + delta));
    }

    @Override
    public boolean connect() {
        connected = true;
        return true;
    }

    @Override
    public void disconnect() {
        connected = false;
    }

    @Override
    public boolean send(String payload) {
        if (!connected) {
            return false;
        }
        double reliability = signalStrength / 100.0;
        return random.nextDouble() < reliability;
    }

    @Override
    public boolean isConnected() {
        return connected;
    }
}
