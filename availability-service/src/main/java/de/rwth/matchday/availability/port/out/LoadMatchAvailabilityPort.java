package de.rwth.matchday.availability.port.out;

import de.rwth.matchday.availability.domain.MatchAvailability;
import de.rwth.matchday.availability.domain.MatchId;
import java.util.List;
import java.util.Optional;

public interface LoadMatchAvailabilityPort {
    Optional<MatchAvailability> loadByMatchId(MatchId matchId);
    List<MatchAvailability> loadAll();
}