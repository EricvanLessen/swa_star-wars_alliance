package de.rwth.matchday.player.port.in;

import de.rwth.matchday.player.domain.model.player.PlayerId;
import de.rwth.matchday.player.domain.model.team.Team;
import de.rwth.matchday.player.domain.model.team.TeamId;

public interface AddTeamMemberUseCase {
    public record AddTeamMemberCommand(TeamId teamId, PlayerId playerId){}
    public Team addTeamMember(AddTeamMemberCommand addTeamMemberCommand);
}
