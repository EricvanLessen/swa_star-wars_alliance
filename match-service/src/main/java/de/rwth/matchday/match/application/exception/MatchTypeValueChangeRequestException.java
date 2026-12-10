package de.rwth.matchday.match.application.exception;

import de.rwth.matchday.common.exceptions.BusinessRuleViolation;
import de.rwth.matchday.match.domain.model.individualmatch.MatchType;

public class MatchTypeValueChangeRequestException extends BusinessRuleViolation {
    public MatchTypeValueChangeRequestException(MatchType given, MatchType present) {
        super("Der Match Typ kann nicht mehr nach Anlegung geändert werden! angegebener Typ: "+ given+", vorhandener Typ: "+present, "MATCH_TYPE_VALUE_CHANGE_REQUEST_EXCEPTION");
    }
}
