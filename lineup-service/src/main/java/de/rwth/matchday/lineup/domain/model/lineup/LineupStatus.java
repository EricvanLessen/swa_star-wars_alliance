package de.rwth.matchday.lineup.domain.model.lineup;

/**
 * Value Object - life cycle of a lineup (R6).
 * PROPOSED -> REVIEWED -> CONFIRMED; PROPOSED or REVIEWED -> REJECTED.
 */
public enum LineupStatus {
    PROPOSED,
    REVIEWED,
    CONFIRMED,
    REJECTED;

    public boolean canTransitionTo(LineupStatus target) {
        return switch (this) {
            case PROPOSED -> target == REVIEWED || target == REJECTED;
            case REVIEWED -> target == CONFIRMED || target == REJECTED;
            case CONFIRMED, REJECTED -> false;
        };
    }
}
