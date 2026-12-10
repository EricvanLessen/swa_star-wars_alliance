package de.rwth.matchday.player.port.in;

import de.rwth.matchday.player.domain.model.player.PlayerId;
import de.rwth.matchday.player.domain.model.team.Team;
import de.rwth.matchday.player.domain.model.team.TeamId;

import java.util.List;

public interface UpdateTeamUseCase {
    // Application: Command
    public record UpdateTeamCommand(TeamId id, String name, String matchFormat, List<PlayerId> members) {
    }

    public Team update(UpdateTeamCommand updateTeamCommand);
}
