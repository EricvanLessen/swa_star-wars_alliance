package de.rwth.matchday.lineup.adapter.in.flow;

import de.rwth.matchday.lineup.domain.model.recommendation.CheckVerdict;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import de.rwth.matchday.lineup.port.in.GetLineupRecommendationQuery;
import lombok.RequiredArgsConstructor;
import org.operaton.bpm.engine.delegate.DelegateExecution;
import org.operaton.bpm.engine.delegate.JavaDelegate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Service task "Evaluate AI verdict" (LineupCheckAfterRankingProcess): makes the verdict of one completed check
 * available to the gateway and the Tasklist form.
 */
@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "true", matchIfMissing = true)
public class EvaluateCheckAdapter implements JavaDelegate {
    private final GetLineupRecommendationQuery getLineupRecommendationQuery;
    private final LineupTexts lineupTexts;

    @Override
    public void execute(DelegateExecution context) {
        LineupRecommendation check = getLineupRecommendationQuery.getRecommendation(
                new RecommendationId(UUID.fromString((String) context.getVariable(FlowVariables.RECOMMENDATION_ID))));
        boolean changeSuggested = check.getVerdict() == CheckVerdict.CHANGE_SUGGESTED;
        // local: every instance of the multi-instance activity checks another planned lineup
        context.setVariableLocal(FlowVariables.CHANGE_SUGGESTED, changeSuggested);
        context.setVariableLocal(FlowVariables.LINEUP_ID, check.getPlanned().lineupId().lineupId().toString());
        context.setVariableLocal(FlowVariables.SUGGESTED_CHANGES,
                changeSuggested ? lineupTexts.changes(check.getPositionChanges()) : "");
        context.setVariableLocal(FlowVariables.RATIONALE, check.getSource() + ": " + check.getRationale());
        context.setVariableLocal(FlowVariables.ACCEPT_CHANGE, false);
    }
}
