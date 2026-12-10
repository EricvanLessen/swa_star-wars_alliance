package de.rwth.matchday.player.application.exception;

import de.rwth.matchday.player.domain.exception.InvalidStateException;
import de.rwth.matchday.player.domain.model.team.TeamId;

public class TeamIsInactiveException extends InvalidStateException {
    public TeamIsInactiveException(TeamId teamId) {
        super("Team "+teamId+" ist inaktiv. Deswegen kann das Team nicht mehr verändert werden", "TEAM_INACTIVE_EXCEPTION");
    }
}
