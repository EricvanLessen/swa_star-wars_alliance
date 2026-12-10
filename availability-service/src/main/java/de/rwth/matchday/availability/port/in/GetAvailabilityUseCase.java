package de.rwth.matchday.availability.port.in;

import de.rwth.matchday.availability.domain.MatchAvailability;
import de.rwth.matchday.availability.domain.MatchId;
import de.rwth.matchday.availability.domain.PlayerId;
import java.util.List;

public interface GetAvailabilityUseCase {
    MatchAvailability get(MatchId matchId);
    List<PlayerId> findAvailablePlayers(MatchId matchId);
}