package de.rwth.matchday.lineup.domain.model.recommendation;

/**
 * Value Object - AI: the answer of the AI service passed the lineup rules. FALLBACK: squad order was used instead.
 */
public enum RecommendationSource {
    AI,
    FALLBACK
}
