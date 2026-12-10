package de.rwth.matchday.ranking.domain.model.standing;

/**
 * Value Object - result of a team match from the own team's point of view (same names as MatchResult in match-service).
 * PENDING is accepted when reading so that it can be rejected with a domain error.
 */
public enum MatchOutcome {
    OWN_WIN,
    OPPONENT_WIN,
    DRAW,
    PENDING
}
