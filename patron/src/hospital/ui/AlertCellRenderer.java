package hospital.ui;

import hospital.core.Alert;
import hospital.core.AlertLevel;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JList;
import java.awt.Color;
import java.awt.Component;

public class AlertCellRenderer extends DefaultListCellRenderer {
    private final Color warningColor = new Color(197, 131, 44);
    private final Color criticalColor = new Color(186, 52, 52);

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        Component component = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
        if (value instanceof Alert alert) {
            setText(alert.toString());
            if (!isSelected) {
                if (alert.getLevel() == AlertLevel.CRITICAL) {
                    component.setForeground(criticalColor);
                } else if (alert.getLevel() == AlertLevel.WARNING) {
                    component.setForeground(warningColor);
                } else {
                    component.setForeground(list.getForeground());
                }
            }
        }
        return component;
    }
}
