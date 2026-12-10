package de.rwth.matchday.lineup.adapter.out.flow;

import de.rwth.matchday.lineup.adapter.in.flow.FlowVariables;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import de.rwth.matchday.lineup.port.out.NotifyRecommendationCompletedPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.operaton.bpm.engine.RuntimeService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * (outgoing) glue code to the workflow engine: message correlation. A workflow instance waiting in
 * "AwaitLineupRecommendation" for this recommendation continues. No waiting instance (e.g. the check was started
 * by the REST API or the answer arrived synchronously) is fine - correlateAll() then simply does nothing.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "true", matchIfMissing = true)
public class OperatonRecommendationCompletedAdapter implements NotifyRecommendationCompletedPort {
    static final String MESSAGE_NAME = "LineupRecommendationCompleted";

    private final RuntimeService runtimeService;

    @Override
    public void recommendationCompleted(RecommendationId recommendationId) {
        int correlated = runtimeService.createMessageCorrelation(MESSAGE_NAME)
                .processInstanceVariableEquals(FlowVariables.RECOMMENDATION_ID, recommendationId.recommendationId().toString())
                .correlateAllWithResult()
                .size();
        if (correlated > 0) {
            log.info("Recommendation {} completed: {} waiting workflow instance(s) continued", recommendationId, correlated);
        }
    }
}
