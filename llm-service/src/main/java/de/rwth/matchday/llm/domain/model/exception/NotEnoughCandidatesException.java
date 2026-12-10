package de.rwth.matchday.llm.domain.model.exception;

import de.rwth.matchday.llm.domain.exception.BusinessRuleViolation;

public class NotEnoughCandidatesException extends BusinessRuleViolation {
    public NotEnoughCandidatesException(int playersNeeded, int candidates) {
        super("Benötigt werden " + playersNeeded + " Spieler, angegeben wurden nur " + candidates + " Kandidaten.", "NOT_ENOUGH_CANDIDATES_EXCEPTION");
    }
}
