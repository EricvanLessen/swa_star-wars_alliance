package de.rwth.matchday.lineup.adapter.in.kafka.lineup;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.util.List;
import java.util.UUID;

/**
 * availability-service sends the list as "availabilitySubmitted" (AllAvailabilitiesSubmittedPayload).
 */
public record AllAvailabilitiesReceivedEventPayload(
        UUID id,
        @JsonAlias("availabilitySubmitted") List<AvailabilityReceivedEventPayload> availablePlayers) {
}
