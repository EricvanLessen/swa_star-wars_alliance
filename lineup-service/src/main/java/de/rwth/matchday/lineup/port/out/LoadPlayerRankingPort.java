package de.rwth.matchday.lineup.port.out;

import de.rwth.matchday.lineup.domain.model.ranking.PlayerRanking;
import de.rwth.matchday.lineup.domain.model.team.TeamId;

public interface LoadPlayerRankingPort {

    /**
     * @return the internal ranking, empty if no result of the team was counted yet
     * @throws de.rwth.matchday.lineup.application.exception.ExternalServiceUnavailableException if the ranking context is not reachable
     */
    PlayerRanking loadPlayerRanking(TeamId teamId);
}
