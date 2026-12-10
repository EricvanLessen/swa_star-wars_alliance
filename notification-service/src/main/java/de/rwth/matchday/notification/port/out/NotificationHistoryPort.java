package de.rwth.matchday.notification.port.out;

import de.rwth.matchday.notification.domain.NotificationDeliveryRecord;
import java.util.List;

public interface NotificationHistoryPort {
    void record(NotificationDeliveryRecord entry);
    List<NotificationDeliveryRecord> loadAll();
}