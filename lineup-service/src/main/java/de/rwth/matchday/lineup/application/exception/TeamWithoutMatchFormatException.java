package de.rwth.matchday.lineup.application.exception;

import de.rwth.matchday.common.exceptions.BusinessRuleViolation;
import de.rwth.matchday.lineup.domain.model.team.TeamId;

public class TeamWithoutMatchFormatException extends BusinessRuleViolation {
    public TeamWithoutMatchFormatException(TeamId teamId) {
        super("Für das Team " + teamId + " ist kein Spielformat (FOUR_PLAYER/SIX_PLAYER) hinterlegt.", "TEAM_WITHOUT_MATCH_FORMAT_EXCEPTION");
    }
}
