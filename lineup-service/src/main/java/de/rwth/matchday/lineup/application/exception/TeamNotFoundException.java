package de.rwth.matchday.lineup.application.exception;

import de.rwth.matchday.common.exceptions.DomainException;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.common.exceptions.NotFoundException;

public class TeamNotFoundException extends NotFoundException {
    public TeamNotFoundException(TeamId teamId) {
        super("Das Team mit der Id " + teamId + " konnte nicht gefunden werden!", "TEAM_NOT_FOUND_EXCEPTION");
    }
}
