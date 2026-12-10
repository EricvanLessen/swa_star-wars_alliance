package de.rwth.matchday.lineup.adapter.in.flow;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.lineup.application.exception.ExternalServiceUnavailableException;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRanking;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.port.out.LoadPlayerRankingPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.operaton.bpm.engine.delegate.DelegateExecution;
import org.operaton.bpm.engine.delegate.JavaDelegate;
import org.operaton.spin.plugin.variable.SpinValues;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Service task "Load player ranking" (LineupProposalProcess): synchronous call to ranking-service.
 * The ranking only enriches the AI request - if ranking-service is down the workflow continues without it.
 */
@Slf4j
@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "true", matchIfMissing = true)
public class RetrieveRankingsAdapter implements JavaDelegate {
    private final ObjectMapper objectMapper;
    private final LoadPlayerRankingPort loadPlayerRankingPort;

    @Override
    public void execute(DelegateExecution context) throws Exception {
        TeamId teamId = new TeamId(UUID.fromString((String) context.getVariable(FlowVariables.TEAM_ID)));
        PlayerRanking ranking;
        try {
            ranking = loadPlayerRankingPort.loadPlayerRanking(teamId);
        } catch (ExternalServiceUnavailableException e) {
            log.warn("Ranking of team {} unavailable, the workflow continues without it: {}", teamId, e.getMessage());
            ranking = PlayerRanking.empty(teamId);
        }
        context.setVariable(FlowVariables.RANKING, SpinValues.jsonValue(objectMapper.writeValueAsString(ranking)).create());
        context.setVariable(FlowVariables.RANKED_PLAYERS, ranking.entries().size());
    }
}
