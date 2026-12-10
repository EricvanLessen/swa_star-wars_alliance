package de.rwth.matchday.lineup.domain.model.recommendation;

/**
 * Value Object - why the AI service was asked.
 * RECOMMENDATION_REQUESTED: the captain wants a suggestion for a match without a planned lineup.
 * CHECK_REQUESTED: before the match the captain asks whether the planned lineup is good (use case 2).
 * RANKING_UPDATED: a match result changed the internal ranking, the planned lineups of the team are checked (use case 1).
 */
public enum RecommendationTrigger {
    RECOMMENDATION_REQUESTED,
    CHECK_REQUESTED,
    RANKING_UPDATED
}
