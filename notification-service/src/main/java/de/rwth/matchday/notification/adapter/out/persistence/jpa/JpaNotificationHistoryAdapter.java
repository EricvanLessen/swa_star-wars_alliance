package de.rwth.matchday.notification.adapter.out.persistence.jpa;

import de.rwth.matchday.notification.domain.MatchId;
import de.rwth.matchday.notification.domain.NotificationDeliveryRecord;
import de.rwth.matchday.notification.domain.PlayerId;
import de.rwth.matchday.notification.port.out.NotificationHistoryPort;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile("mysql")
public class JpaNotificationHistoryAdapter implements NotificationHistoryPort {

    private final SpringDataNotificationHistoryRepository repository;

    public JpaNotificationHistoryAdapter(SpringDataNotificationHistoryRepository repository) {
        this.repository = repository;
    }

    @Override
    public void record(NotificationDeliveryRecord entry) {
        repository.save(new NotificationHistoryJpaEntity(
                entry.notificationId(),
                entry.matchId() == null ? null : entry.matchId().value(),
                entry.playerId().value(),
                entry.channel(),
                entry.eventType(),
                entry.subject(),
                entry.status(),
                entry.detail(),
                entry.recordedAt()));
    }

    @Override
    public List<NotificationDeliveryRecord> loadAll() {
        return repository.findAllByOrderByRecordedAtAsc().stream()
                .map(e -> new NotificationDeliveryRecord(
                        e.getNotificationId(),
                        e.getMatchId() == null ? null : new MatchId(e.getMatchId()),
                        new PlayerId(e.getPlayerId()),
                        e.getChannel(),
                        e.getEventType(),
                        e.getSubject(),
                        e.getStatus(),
                        e.getDetail(),
                        e.getRecordedAt()))
                .toList();
    }
}