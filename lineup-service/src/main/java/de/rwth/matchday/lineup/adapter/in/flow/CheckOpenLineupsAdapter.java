package de.rwth.matchday.lineup.adapter.in.flow;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRanking;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.port.in.CheckLineupsAfterRankingUpdateUseCase;
import de.rwth.matchday.lineup.port.in.CheckLineupsAfterRankingUpdateUseCase.RankingUpdatedCommand;
import lombok.RequiredArgsConstructor;
import org.operaton.bpm.engine.delegate.DelegateExecution;
import org.operaton.bpm.engine.delegate.JavaDelegate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service task "Start AI checks of planned lineups" (LineupCheckAfterRankingProcess): use case 1 - one AI check per
 * open lineup of the team, with the ranking carried by PlayerRankingUpdatedEvent.
 */
@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "true", matchIfMissing = true)
public class CheckOpenLineupsAdapter implements JavaDelegate {
    private final ObjectMapper objectMapper;
    private final CheckLineupsAfterRankingUpdateUseCase checkLineupsAfterRankingUpdateUseCase;

    @Override
    public void execute(DelegateExecution context) throws Exception {
        TeamId teamId = new TeamId(UUID.fromString((String) context.getVariable(FlowVariables.TEAM_ID)));
        MatchId playedMatchId = new MatchId(UUID.fromString((String) context.getVariable(FlowVariables.PLAYED_MATCH_ID)));
        PlayerRanking ranking = objectMapper.readValue(context.getVariable(FlowVariables.RANKING).toString(), PlayerRanking.class);

        List<LineupRecommendation> checks = checkLineupsAfterRankingUpdateUseCase.checkOpenLineups(
                new RankingUpdatedCommand(teamId, playedMatchId, ranking));
        context.setVariable(FlowVariables.RECOMMENDATION_IDS, checks.stream()
                .map(check -> check.getId().recommendationId().toString())
                .collect(Collectors.joining(",")));
        context.setVariable(FlowVariables.RECOMMENDATION_COUNT, checks.size());
    }
}
