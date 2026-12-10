package de.rwth.matchday.lineup.adapter.in.flow;

import de.rwth.matchday.common.exceptions.DomainException;
import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.lineup.LineupComposition;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.port.in.GetLineupRecommendationQuery;
import de.rwth.matchday.lineup.port.in.ProposeLineupUseCase;
import de.rwth.matchday.lineup.port.in.ProposeLineupUseCase.ProposeLineupCommand;
import lombok.RequiredArgsConstructor;
import org.operaton.bpm.engine.delegate.BpmnError;
import org.operaton.bpm.engine.delegate.DelegateExecution;
import org.operaton.bpm.engine.delegate.JavaDelegate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Service task "Propose lineup" (LineupProposalProcess): the AI suggestion (or the fallback) becomes a PROPOSED
 * lineup of the captain. Compensated by "Withdraw proposed lineup" if the captain does not decide in time.
 */
@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "true", matchIfMissing = true)
public class ProposeSuggestedLineupAdapter implements JavaDelegate {
    private final GetLineupRecommendationQuery getLineupRecommendationQuery;
    private final ProposeLineupUseCase proposeLineupUseCase;
    private final LineupTexts lineupTexts;

    @Override
    public void execute(DelegateExecution context) {
        LineupRecommendation recommendation = getLineupRecommendationQuery.getRecommendation(
                new RecommendationId(UUID.fromString((String) context.getVariable(FlowVariables.RECOMMENDATION_ID))));
        LineupComposition composition = recommendation.getComposition();
        try {
            Lineup lineup = proposeLineupUseCase.propose(new ProposeLineupCommand(
                    new MatchId(UUID.fromString((String) context.getVariable(FlowVariables.MATCH_ID))),
                    new TeamId(UUID.fromString((String) context.getVariable(FlowVariables.TEAM_ID))),
                    new PlayerId(UUID.fromString((String) context.getVariable(FlowVariables.CAPTAIN_ID))),
                    composition.singles(), composition.doubles()));
            context.setVariable(FlowVariables.LINEUP_ID, lineup.getId().lineupId().toString());
            context.setVariable(FlowVariables.PROPOSED_LINEUP, lineupTexts.composition(composition));
            context.setVariable(FlowVariables.RATIONALE, recommendation.getSource() + ": " + recommendation.getRationale());
        } catch (DomainException e) {
            // e.g. R1: there already is a lineup for this match
            context.setVariable(FlowVariables.FAILURE_REASON, e.getMessage());
            throw new BpmnError(FlowVariables.ERROR_LINEUP_NOT_POSSIBLE, e.getMessage());
        }
    }
}
