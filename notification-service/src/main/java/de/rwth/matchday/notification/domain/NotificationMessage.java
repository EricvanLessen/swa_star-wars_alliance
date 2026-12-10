package de.rwth.matchday.notification.domain;

import java.time.Instant;
import java.util.UUID;

public record NotificationMessage(
        UUID notificationId,
        MatchId matchId,
        PlayerId playerId,
        String recipientName,
        ContactInfo contactInfo,
        ContactChannel channel,
        NotificationEventType eventType,
        String subject,
        String body,
        Instant createdAt) {}