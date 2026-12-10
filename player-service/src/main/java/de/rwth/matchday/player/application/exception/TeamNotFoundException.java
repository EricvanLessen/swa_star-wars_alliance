package de.rwth.matchday.player.application.exception;

import de.rwth.matchday.player.domain.exception.NotFoundException;
import de.rwth.matchday.player.domain.model.team.TeamId;

public class TeamNotFoundException extends NotFoundException {
    public TeamNotFoundException(TeamId teamId) {
        super("Team konnte nicht gefunden werden: "+ teamId, "TEAM_NOT_FOUND_EXCEPTION");
    }
}
