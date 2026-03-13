package hospital.bridge;

import java.util.Random;

public class WiredConnection implements Connection {
    private final Random random = new Random();
    private boolean connected;

    @Override
    public String getName() {
        return "Wired LAN";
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
        return random.nextDouble() > 0.01;
    }

    @Override
    public boolean isConnected() {
        return connected;
    }
}
