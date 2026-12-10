package de.rwth.matchday.llm.domain.model.exception;

import de.rwth.matchday.llm.domain.exception.BusinessRuleViolation;

import java.util.UUID;

public class DuplicateCandidateException extends BusinessRuleViolation {
    public DuplicateCandidateException(UUID playerId) {
        super("Der Spieler " + playerId + " ist mehrfach als Kandidat angegeben.", "DUPLICATE_CANDIDATE_EXCEPTION");
    }
}
