package de.rwth.matchday.lineup.adapter.in.flow;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.common.exceptions.DomainException;
import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRanking;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.Squad;
import de.rwth.matchday.lineup.port.in.CompleteLineupRecommendationsRequestUseCase;
import de.rwth.matchday.lineup.port.in.CompleteLineupRecommendationsRequestUseCase.CompleteLineupRecommendationRequestCommand;
import lombok.RequiredArgsConstructor;
import org.operaton.bpm.engine.delegate.BpmnError;
import org.operaton.bpm.engine.delegate.DelegateExecution;
import org.operaton.bpm.engine.delegate.JavaDelegate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service task "Request AI lineup suggestion" (LineupProposalProcess): asks the AI service with the squad,
 * the submitted availability and the ranking collected by the previous steps. Depending on lineup.advisor.mode the
 * answer is already there (sync-http, fallback) or arrives later - "Await AI recommendation" handles both.
 */
@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "true", matchIfMissing = true)
public class ProposeLineupAdapter implements JavaDelegate {
    private final ObjectMapper objectMapper;
    private final CompleteLineupRecommendationsRequestUseCase completeLineupRecommendationsRequestUseCase;

    @Override
    public void execute(DelegateExecution context) throws Exception {
        MatchId matchId = new MatchId(UUID.fromString((String) context.getVariable(FlowVariables.MATCH_ID)));
        Squad squad = objectMapper.readValue(context.getVariable(FlowVariables.SQUAD).toString(), Squad.class);
        PlayerRanking ranking = objectMapper.readValue(context.getVariable(FlowVariables.RANKING).toString(), PlayerRanking.class);
        Availability availability = Availability.of(availablePlayers((String) context.getVariable(FlowVariables.AVAILABLE_PLAYERS)));
        try {
            LineupRecommendation recommendation = completeLineupRecommendationsRequestUseCase.request(
                    new CompleteLineupRecommendationRequestCommand(matchId, squad, availability, ranking));
            context.setVariable(FlowVariables.RECOMMENDATION_ID, recommendation.getId().recommendationId().toString());
        } catch (DomainException e) {
            // e.g. not enough available players for the match format
            context.setVariable(FlowVariables.FAILURE_REASON, e.getMessage());
            throw new BpmnError(FlowVariables.ERROR_LINEUP_NOT_POSSIBLE, e.getMessage());
        }
    }

    static Set<PlayerId> availablePlayers(String commaSeparated) {
        if (commaSeparated == null || commaSeparated.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(commaSeparated.split(","))
                .map(id -> new PlayerId(UUID.fromString(id.trim())))
                .collect(Collectors.toSet());
    }
}
