package de.rwth.matchday.llm.domain.model.exception;

import de.rwth.matchday.llm.domain.exception.BusinessRuleViolation;

public class InvalidCandidateException extends BusinessRuleViolation {
    public InvalidCandidateException() {
        super("Jeder Kandidat braucht eine playerId.", "INVALID_CANDIDATE_EXCEPTION");
    }
}
