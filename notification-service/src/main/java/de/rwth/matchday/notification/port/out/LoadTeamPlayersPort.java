package de.rwth.matchday.notification.port.out;

import de.rwth.matchday.notification.domain.PlayerId;
import de.rwth.matchday.notification.domain.TeamId;
import java.util.Set;

public interface LoadTeamPlayersPort {
    Set<PlayerId> loadPlayersForTeams(Set<TeamId> teamIds);
}