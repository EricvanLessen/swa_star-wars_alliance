package de.rwth.matchday.match.application.exception;

import de.rwth.matchday.common.exceptions.NotFoundException;
import de.rwth.matchday.match.domain.model.match.Team;

public class TeamNotFoundException extends NotFoundException {
    public TeamNotFoundException(Team teamid) {
        super("Das Team mit der Id: " +teamid+ "konnte nicht gefunden werden!", "TEAM_NOT_FOUND_EXCEPTION");
    }
}
