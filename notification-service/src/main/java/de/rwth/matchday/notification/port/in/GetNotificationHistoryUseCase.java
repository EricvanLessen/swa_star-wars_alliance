package de.rwth.matchday.notification.port.in;

import de.rwth.matchday.notification.domain.NotificationDeliveryRecord;
import java.util.List;

public interface GetNotificationHistoryUseCase {
    List<NotificationDeliveryRecord> listHistory();
}