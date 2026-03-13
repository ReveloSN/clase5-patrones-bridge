package hospital.bridge;

import java.util.Random;

public class BluetoothConnection implements Connection {
    private final Random random = new Random();
    private boolean connected;
    private int interference = 10;

    @Override
    public String getName() {
        return "Bluetooth LE";
    }

    public void addInterference(int amount) {
        interference = Math.min(60, Math.max(0, interference + amount));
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
        double reliability = 1.0 - (interference / 100.0);
        return random.nextDouble() < reliability;
    }

    @Override
    public boolean isConnected() {
        return connected;
    }
}
