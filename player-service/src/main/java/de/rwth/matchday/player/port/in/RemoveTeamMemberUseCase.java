package de.rwth.matchday.player.port.in;

import de.rwth.matchday.player.domain.model.player.PlayerId;
import de.rwth.matchday.player.domain.model.team.Team;
import de.rwth.matchday.player.domain.model.team.TeamId;

public interface RemoveTeamMemberUseCase {
    public record RemoveTeamMemberCommand(TeamId id, PlayerId playerId){}
    Team removeTeamMember(RemoveTeamMemberCommand command);
}
