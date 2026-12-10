package de.rwth.matchday.lineup.domain.model.exception;

import de.rwth.matchday.common.exceptions.DomainException;
import de.rwth.matchday.common.exceptions.BusinessRuleViolation;

// R5: n/2 doubles, every lined up player plays exactly one doubles
public class InvalidDoublesException extends BusinessRuleViolation {
    public InvalidDoublesException(String detail) {
        super("Ungültige Doppel: " + detail, "INVALID_DOUBLES_EXCEPTION");
    }
}
