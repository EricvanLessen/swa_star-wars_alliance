package de.rwth.matchday.player.port.in;

import de.rwth.matchday.player.domain.model.team.Team;
import de.rwth.matchday.player.domain.model.team.TeamId;

public interface DeleteTeamUseCase {
    Team deleteTeam(TeamId teamId);
}
