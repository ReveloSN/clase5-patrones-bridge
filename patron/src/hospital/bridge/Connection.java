package hospital.bridge;

public interface Connection {
    String getName();
    boolean connect();
    void disconnect();
    boolean send(String payload);
    boolean isConnected();
}
