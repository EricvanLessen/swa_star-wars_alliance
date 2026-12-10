package de.rwth.matchday.lineup.domain.model.recommendation;

/**
 * Value Object - PENDING while the AI service is working (asynchronous interaction styles), COMPLETED afterwards.
 */
public enum RecommendationStatus {
    PENDING,
    COMPLETED
}
