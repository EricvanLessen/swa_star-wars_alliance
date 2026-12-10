package de.rwth.matchday.ranking.port.in;

import de.rwth.matchday.ranking.domain.model.ranking.TeamPlayerRanking;
import de.rwth.matchday.ranking.domain.model.team.TeamId;

public interface GetPlayerRankingQuery {

    /**
     * @return the ranking of the team, an empty ranking if no match was counted yet
     */
    TeamPlayerRanking getPlayerRanking(TeamId teamId);
}
