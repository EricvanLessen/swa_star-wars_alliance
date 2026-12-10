package de.rwth.matchday.lineup.port.out;

import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;

/**
 * Tells whoever waits for an AI recommendation (e.g. a running workflow) that it is completed -
 * with the AI answer or with the fallback, synchronously or asynchronously.
 */
public interface NotifyRecommendationCompletedPort {

    void recommendationCompleted(RecommendationId recommendationId);
}
