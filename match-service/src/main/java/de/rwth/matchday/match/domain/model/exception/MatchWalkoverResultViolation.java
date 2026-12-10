package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.BusinessRuleViolation;
import de.rwth.matchday.match.domain.model.match.MatchResult;

public class MatchWalkoverResultViolation extends BusinessRuleViolation {
    public MatchWalkoverResultViolation(MatchResult value) {
        super("Bei einem Walkover kann unser Team nur Gewinnen oder Verlieren. Erhaltenes Ergebnis: " + value.toString(), "MATCH_WALKOVER_RESULT_VIOLATION" );
    }
}
