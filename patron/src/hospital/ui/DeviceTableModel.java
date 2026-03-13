package hospital.ui;

import hospital.device.MedicalDevice;

import javax.swing.table.AbstractTableModel;
import java.util.List;

public class DeviceTableModel extends AbstractTableModel {
    private final List<MedicalDevice> devices;
    private final String[] columns = {"ID", "Type", "Patient", "Device"};

    public DeviceTableModel(List<MedicalDevice> devices) {
        this.devices = devices;
    }

    @Override
    public int getRowCount() {
        return devices.size();
    }

    @Override
    public int getColumnCount() {
        return columns.length;
    }

    @Override
    public String getColumnName(int column) {
        return columns[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        MedicalDevice device = devices.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> device.getId();
            case 1 -> device.getType().name();
            case 2 -> device.getPatient().getName();
            case 3 -> device.getDisplayName();
            default -> "";
        };
    }

    public MedicalDevice getDeviceAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= devices.size()) {
            return null;
        }
        return devices.get(rowIndex);
    }
}
