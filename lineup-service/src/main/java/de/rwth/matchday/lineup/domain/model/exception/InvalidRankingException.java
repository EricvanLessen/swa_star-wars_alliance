package de.rwth.matchday.lineup.domain.model.exception;


import de.rwth.matchday.common.exceptions.BusinessRuleViolation;

// a ranking (e.g. the answer of the AI service) that cannot be turned into a valid lineup
public class InvalidRankingException extends BusinessRuleViolation {
    public InvalidRankingException(String detail) {
        super("Ungültige Rangfolge: " + detail, "INVALID_RANKING_EXCEPTION");
    }
}
