package de.rwth.matchday.ranking.domain.model.exception;

import de.rwth.matchday.ranking.domain.exception.BusinessRuleViolation;

// standings are kept per season, e.g. "2026/27"
public class InvalidSeasonException extends BusinessRuleViolation {
    public InvalidSeasonException() {
        super("Die Saison muss angegeben werden, z. B. 2026/27.", "INVALID_SEASON_EXCEPTION");
    }
}
