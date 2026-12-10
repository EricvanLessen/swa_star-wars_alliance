package de.rwth.matchday.lineup.domain.model.recommendation;

/**
 * Value Object - result of checking a planned lineup: the suggested singles order is the planned one or not.
 */
public enum CheckVerdict {
    KEEP_PLANNED,
    CHANGE_SUGGESTED
}
