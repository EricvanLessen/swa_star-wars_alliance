package de.rwth.matchday.lineup.adapter.out.flow;

import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import de.rwth.matchday.lineup.port.out.NotifyRecommendationCompletedPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Used when the workflow engine is switched off - nobody waits for a recommendation then.
 */
@Component
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "false")
public class NoOpRecommendationCompletedAdapter implements NotifyRecommendationCompletedPort {

    @Override
    public void recommendationCompleted(RecommendationId recommendationId) {
        // nothing to notify
    }
}
