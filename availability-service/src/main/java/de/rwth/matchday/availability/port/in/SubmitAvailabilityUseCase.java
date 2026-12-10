package de.rwth.matchday.availability.port.in;

import de.rwth.matchday.availability.domain.AvailabilityStatus;
import de.rwth.matchday.availability.domain.MatchAvailability;
import de.rwth.matchday.availability.domain.MatchId;
import de.rwth.matchday.availability.domain.PlayerId;

public interface SubmitAvailabilityUseCase {
    MatchAvailability submit(MatchId matchId, PlayerId playerId, AvailabilityStatus status);
}
