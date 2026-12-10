package de.rwth.matchday.lineup.adapter.out.ranking;

import de.rwth.matchday.lineup.domain.model.ranking.PlayerRanking;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.port.out.LoadPlayerRankingPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default without ranking-service: the AI service only gets the candidates, without Bilanz.
 */
@Component
@ConditionalOnProperty(name = "lineup.ranking.source", havingValue = "none", matchIfMissing = true)
public class NoRankingAdapter implements LoadPlayerRankingPort {

    @Override
    public PlayerRanking loadPlayerRanking(TeamId teamId) {
        return PlayerRanking.empty(teamId);
    }
}
