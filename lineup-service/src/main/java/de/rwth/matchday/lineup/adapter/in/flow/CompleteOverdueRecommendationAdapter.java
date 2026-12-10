package de.rwth.matchday.lineup.adapter.in.flow;

import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import de.rwth.matchday.lineup.port.in.CompleteLineupRecommendationUseCase;
import lombok.RequiredArgsConstructor;
import org.operaton.bpm.engine.delegate.DelegateExecution;
import org.operaton.bpm.engine.delegate.JavaDelegate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Service task "Use fallback lineup" (AwaitLineupRecommendationProcess): the waiting time is over. Normally the
 * timeout scheduler already completed the recommendation with the fallback - then this is a no-op (idempotent).
 */
@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "true", matchIfMissing = true)
public class CompleteOverdueRecommendationAdapter implements JavaDelegate {
    static final String REASON = "Workflow hat nicht rechtzeitig eine Antwort des KI-Dienstes erhalten";

    private final CompleteLineupRecommendationUseCase completeLineupRecommendationUseCase;

    @Override
    public void execute(DelegateExecution context) {
        completeLineupRecommendationUseCase.completeWithFallback(
                new RecommendationId(UUID.fromString((String) context.getVariable(FlowVariables.RECOMMENDATION_ID))), REASON);
    }
}
