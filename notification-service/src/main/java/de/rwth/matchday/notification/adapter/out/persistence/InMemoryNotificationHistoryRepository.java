package de.rwth.matchday.notification.adapter.out.persistence;

import de.rwth.matchday.notification.domain.NotificationDeliveryRecord;
import de.rwth.matchday.notification.port.out.NotificationHistoryPort;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile("!mysql")
public class InMemoryNotificationHistoryRepository implements NotificationHistoryPort {

    private final List<NotificationDeliveryRecord> records = new CopyOnWriteArrayList<>();

    @Override
    public void record(NotificationDeliveryRecord entry) {
        records.add(entry);
    }

    @Override
    public List<NotificationDeliveryRecord> loadAll() {
        return List.copyOf(records);
    }
}