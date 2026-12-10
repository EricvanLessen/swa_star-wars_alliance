package de.rwth.matchday.ranking.domain.model.exception;

import de.rwth.matchday.ranking.domain.exception.BusinessRuleViolation;

// only a completed and confirmed team match result enters the standings
public class InvalidResultException extends BusinessRuleViolation {
    public InvalidResultException(String detail) {
        super("Ungültiges Mannschaftsergebnis: " + detail, "INVALID_RESULT_EXCEPTION");
    }
}
