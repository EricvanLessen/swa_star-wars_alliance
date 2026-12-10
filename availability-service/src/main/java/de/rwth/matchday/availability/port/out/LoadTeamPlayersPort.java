package de.rwth.matchday.availability.port.out;

import de.rwth.matchday.availability.domain.PlayerId;
import de.rwth.matchday.availability.domain.TeamId;
import java.util.Map;
import java.util.Set;

public interface LoadTeamPlayersPort {
    Map<TeamId, Set<PlayerId>> loadPlayersForTeams(Set<TeamId> teamIds);
}