package de.rwth.matchday.lineup.port.in;

import de.rwth.matchday.lineup.domain.model.recommendation.LineupAdvice;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;

/**
 * Used by the asynchronous driving adapters (Kafka reply listener, HTTP job poller, timeout scheduler).
 * Late or duplicate answers are ignored, therefore the methods are idempotent and return whether something changed.
 */
public interface CompleteLineupRecommendationUseCase {

    boolean completeWithAdvice(RecommendationId recommendationId, LineupAdvice advice);

    boolean completeWithFallback(RecommendationId recommendationId, String reason);

    int completeOverdueRecommendations();
}
