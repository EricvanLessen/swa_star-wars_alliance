package de.rwth.matchday.lineup.adapter.in.flow;

import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationStatus;
import de.rwth.matchday.lineup.port.in.GetLineupRecommendationQuery;
import lombok.RequiredArgsConstructor;
import org.operaton.bpm.engine.delegate.DelegateExecution;
import org.operaton.bpm.engine.delegate.JavaDelegate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Service task "Load recommendation status" (AwaitLineupRecommendationProcess): with sync-http or the fallback the
 * recommendation is already completed and nothing has to be awaited.
 */
@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "true", matchIfMissing = true)
public class LoadRecommendationStatusAdapter implements JavaDelegate {
    private final GetLineupRecommendationQuery getLineupRecommendationQuery;

    @Override
    public void execute(DelegateExecution context) {
        RecommendationStatus status = getLineupRecommendationQuery.getRecommendation(
                new RecommendationId(UUID.fromString((String) context.getVariable(FlowVariables.RECOMMENDATION_ID)))).getStatus();
        context.setVariable(FlowVariables.RECOMMENDATION_COMPLETED, status == RecommendationStatus.COMPLETED);
    }
}
