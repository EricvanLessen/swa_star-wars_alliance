package de.rwth.matchday.ranking.port.out;

import de.rwth.matchday.ranking.domain.model.ranking.TeamPlayerRanking;
import de.rwth.matchday.ranking.domain.model.team.TeamId;

public interface LoadPlayerRankingPort {

    /**
     * @return the ranking or null if nothing was recorded for the team
     */
    TeamPlayerRanking loadPlayerRanking(TeamId teamId);
}
