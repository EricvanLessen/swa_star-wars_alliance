package de.rwth.matchday.notification.adapter.out.persistence.jpa;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataNotificationHistoryRepository
        extends JpaRepository<NotificationHistoryJpaEntity, UUID> {
    List<NotificationHistoryJpaEntity> findAllByOrderByRecordedAtAsc();
}