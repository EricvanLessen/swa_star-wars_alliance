package de.rwth.matchday.lineup.port.out;

import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.match.MatchId;

public interface LoadAvailabilityPort {

    Availability loadAvailability(MatchId matchId);
}
