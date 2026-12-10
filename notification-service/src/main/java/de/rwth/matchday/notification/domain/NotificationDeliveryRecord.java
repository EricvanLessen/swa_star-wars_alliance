package de.rwth.matchday.notification.domain;

import java.time.Instant;
import java.util.UUID;

public record NotificationDeliveryRecord(
        UUID notificationId,
        MatchId matchId,
        PlayerId playerId,
        ContactChannel channel,
        NotificationEventType eventType,
        String subject,
        DeliveryStatus status,
        String detail,
        Instant recordedAt) {

    public enum DeliveryStatus { SENT, SKIPPED, FAILED }
}