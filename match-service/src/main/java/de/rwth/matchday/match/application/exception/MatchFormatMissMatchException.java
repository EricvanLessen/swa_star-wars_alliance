package de.rwth.matchday.match.application.exception;

import de.rwth.matchday.common.exceptions.BusinessRuleViolation;
import de.rwth.matchday.match.domain.model.match.MatchFormat;

public class MatchFormatMissMatchException extends BusinessRuleViolation {
    public MatchFormatMissMatchException(MatchFormat given, MatchFormat found) {
        super("Das angegebene Match Format :" +given+" stimmt nicht mit dem im Team hinterlegten Format: "+ found+" überein!", "MATCH_FORMAT_MISSMATCH_EXCEPTION");
    }
}
