package de.rwth.matchday.availability.adapter.out.messaging.kafka;

import java.util.List;
import java.util.UUID;

public record AllAvailabilitiesSubmittedPayload(
        UUID id,
        List<AvailabilitySubmittedPayload> availabilitySubmitted
) {

}
