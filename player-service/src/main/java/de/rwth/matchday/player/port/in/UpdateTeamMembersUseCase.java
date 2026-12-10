package de.rwth.matchday.player.port.in;

import de.rwth.matchday.player.domain.model.player.PlayerId;
import de.rwth.matchday.player.domain.model.team.Team;
import de.rwth.matchday.player.domain.model.team.TeamId;

import java.util.List;

public interface UpdateTeamMembersUseCase {

    public record UpdateTeamMembersCommand(TeamId teamId, List<PlayerId> members){}
    public Team updateTeamMembers(UpdateTeamMembersCommand updateTeamMembers);
}
