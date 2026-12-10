package de.rwth.matchday.lineup.adapter.in.flow;

import de.rwth.matchday.common.exceptions.DomainException;
import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.lineup.LineupComposition;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.lineup.RejectionReason;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import de.rwth.matchday.lineup.port.in.GetLineupQuery;
import de.rwth.matchday.lineup.port.in.GetLineupRecommendationQuery;
import de.rwth.matchday.lineup.port.in.ProposeLineupUseCase;
import de.rwth.matchday.lineup.port.in.ProposeLineupUseCase.ProposeLineupCommand;
import de.rwth.matchday.lineup.port.in.RejectLineupUseCase;
import de.rwth.matchday.lineup.port.in.RejectLineupUseCase.RejectLineupCommand;
import lombok.RequiredArgsConstructor;
import org.operaton.bpm.engine.delegate.BpmnError;
import org.operaton.bpm.engine.delegate.DelegateExecution;
import org.operaton.bpm.engine.delegate.JavaDelegate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Service task "Apply suggested lineup" (LineupCheckAfterRankingProcess): the captain accepted the AI suggestion.
 * A lineup is never changed in place (R6) - the planned one is rejected and the suggestion is proposed again by
 * the same proposer, so it has to pass the four-eyes review again.
 */
@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "true", matchIfMissing = true)
public class ApplySuggestedLineupAdapter implements JavaDelegate {
    static final String REASON = "Ersetzt durch KI-Vorschlag nach Ranking-Update";

    private final GetLineupQuery getLineupQuery;
    private final GetLineupRecommendationQuery getLineupRecommendationQuery;
    private final RejectLineupUseCase rejectLineupUseCase;
    private final ProposeLineupUseCase proposeLineupUseCase;

    @Override
    public void execute(DelegateExecution context) {
        Lineup planned = getLineupQuery.getLineup(new LineupId(UUID.fromString((String) context.getVariable(FlowVariables.LINEUP_ID))));
        LineupRecommendation check = getLineupRecommendationQuery.getRecommendation(
                new RecommendationId(UUID.fromString((String) context.getVariable(FlowVariables.RECOMMENDATION_ID))));
        LineupComposition suggestion = check.getComposition();
        try {
            rejectLineupUseCase.reject(new RejectLineupCommand(planned.getId(), planned.getProposedBy(), new RejectionReason(REASON)));
            Lineup replacement = proposeLineupUseCase.propose(new ProposeLineupCommand(planned.getMatchId(), planned.getTeamId(),
                    planned.getProposedBy(), suggestion.singles(), suggestion.doubles(), planned.getScheduleId()));
            context.setVariableLocal(FlowVariables.LINEUP_ID, replacement.getId().lineupId().toString());
        } catch (DomainException e) {
            // e.g. the planned lineup was confirmed in the meantime or a suggested player is no longer available
            context.setVariable(FlowVariables.FAILURE_REASON, e.getMessage());
            throw new BpmnError(FlowVariables.ERROR_LINEUP_NOT_POSSIBLE, e.getMessage());
        }
    }
}
