package de.rwth.matchday.notification.adapter.out.persistence.jpa;

import de.rwth.matchday.notification.domain.ContactChannel;
import de.rwth.matchday.notification.domain.NotificationDeliveryRecord.DeliveryStatus;
import de.rwth.matchday.notification.domain.NotificationEventType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_history")
public class NotificationHistoryJpaEntity {

    @Id
    @Column(name = "notification_id", nullable = false, columnDefinition = "BINARY(16)")
    private UUID notificationId;

    @Column(name = "match_id", columnDefinition = "BINARY(16)")
    private UUID matchId;

    @Column(name = "player_id", nullable = false, columnDefinition = "BINARY(16)")
    private UUID playerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel")
    private ContactChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private NotificationEventType eventType;

    @Column(name = "subject", length = 512)
    private String subject;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private DeliveryStatus status;

    @Column(name = "detail", length = 1000)
    private String detail;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    protected NotificationHistoryJpaEntity() {}

    public NotificationHistoryJpaEntity(
            UUID notificationId,
            UUID matchId,
            UUID playerId,
            ContactChannel channel,
            NotificationEventType eventType,
            String subject,
            DeliveryStatus status,
            String detail,
            Instant recordedAt) {
        this.notificationId = notificationId;
        this.matchId = matchId;
        this.playerId = playerId;
        this.channel = channel;
        this.eventType = eventType;
        this.subject = subject;
        this.status = status;
        this.detail = detail;
        this.recordedAt = recordedAt;
    }

    public UUID getNotificationId() { return notificationId; }
    public UUID getMatchId() { return matchId; }
    public UUID getPlayerId() { return playerId; }
    public ContactChannel getChannel() { return channel; }
    public NotificationEventType getEventType() { return eventType; }
    public String getSubject() { return subject; }
    public DeliveryStatus getStatus() { return status; }
    public String getDetail() { return detail; }
    public Instant getRecordedAt() { return recordedAt; }
}