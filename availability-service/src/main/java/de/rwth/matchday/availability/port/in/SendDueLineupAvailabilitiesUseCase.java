package de.rwth.matchday.availability.port.in;

import de.rwth.matchday.availability.domain.MatchId;
import java.util.List;

public interface SendDueLineupAvailabilitiesUseCase {
    List<MatchId> processDueTeamDeadlines();
}