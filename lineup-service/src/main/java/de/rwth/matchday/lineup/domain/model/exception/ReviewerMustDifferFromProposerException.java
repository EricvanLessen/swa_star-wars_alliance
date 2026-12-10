package de.rwth.matchday.lineup.domain.model.exception;

import de.rwth.matchday.common.exceptions.BusinessRuleViolation;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;

// R6: four-eyes principle
public class ReviewerMustDifferFromProposerException extends BusinessRuleViolation {
    public ReviewerMustDifferFromProposerException(PlayerId reviewer) {
        super("Vier-Augen-Prinzip: Der Spieler " + reviewer + " hat die Aufstellung vorgeschlagen und darf sie nicht selbst prüfen.", "REVIEWER_MUST_DIFFER_FROM_PROPOSER_EXCEPTION");
    }
}
