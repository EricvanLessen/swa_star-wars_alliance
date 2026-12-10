package de.rwth.matchday.match.application.exception;

import de.rwth.matchday.common.exceptions.BusinessRuleViolation;
import de.rwth.matchday.match.domain.model.match.MatchStatus;

public class MatchStatusIllegalChangeRequestException extends BusinessRuleViolation {

    public MatchStatusIllegalChangeRequestException(MatchStatus status) {
        super("Der angegebene Wert für Match Status: "+status+" ist nicht erlaubt. Erlaubt sind CANCELLED, SCHEDULED or WALKOVER", "MATCH_STATUS_ILLEGAL_CHANGE_REQUEST_EXCEPTION");
    }
}
