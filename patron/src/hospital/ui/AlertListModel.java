package hospital.ui;

import hospital.core.Alert;

import javax.swing.AbstractListModel;
import java.util.ArrayList;
import java.util.List;

public class AlertListModel extends AbstractListModel<Alert> {
    private final List<Alert> alerts = new ArrayList<>();

    @Override
    public int getSize() {
        return alerts.size();
    }

    @Override
    public Alert getElementAt(int index) {
        return alerts.get(index);
    }

    public void add(Alert alert) {
        int index = alerts.size();
        alerts.add(alert);
        fireIntervalAdded(this, index, index);
    }

    public void clear() {
        int last = alerts.size() - 1;
        alerts.clear();
        if (last >= 0) {
            fireIntervalRemoved(this, 0, last);
        }
    }
}
