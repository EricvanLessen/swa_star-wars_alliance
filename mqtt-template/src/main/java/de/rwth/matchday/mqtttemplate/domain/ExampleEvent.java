package de.rwth.matchday.mqtttemplate.domain;

import java.time.Instant;
import java.util.UUID;

/** Pure domain event representation (replace with your service's real domain entity/event). */
public record ExampleEvent(
        UUID eventId,
        UUID aggregateId,
        String eventType,
        String payload,
        Instant occurredAt) {

    public ExampleEvent {
        if (eventId == null || aggregateId == null)
            throw new IllegalArgumentException("eventId and aggregateId are required");
        if (eventType == null || eventType.isBlank())
            throw new IllegalArgumentException("eventType is required");
        if (payload == null)
            payload = "";
        if (occurredAt == null)
            occurredAt = Instant.now();
    }
}