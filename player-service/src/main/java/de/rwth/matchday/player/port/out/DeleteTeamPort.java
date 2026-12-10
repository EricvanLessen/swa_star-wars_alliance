package de.rwth.matchday.player.port.out;

import de.rwth.matchday.player.domain.model.team.Team;
import de.rwth.matchday.player.domain.model.team.TeamId;

public interface DeleteTeamPort {
    Team deleteTeam(TeamId id);
}
