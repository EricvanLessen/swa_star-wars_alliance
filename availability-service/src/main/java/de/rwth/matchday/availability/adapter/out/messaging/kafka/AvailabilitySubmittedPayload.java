package de.rwth.matchday.availability.adapter.out.messaging.kafka;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Set;
import java.util.UUID;

public record AvailabilitySubmittedPayload(
        UUID id,
        UUID teamId,
        Set<UUID> availablePlayers,
        Set<UUID> notSurePlayers) {}