package de.rwth.matchday.ranking.port.out;

import de.rwth.matchday.ranking.domain.model.ranking.TeamPlayerRanking;

public interface SavePlayerRankingPort {

    void savePlayerRanking(TeamPlayerRanking ranking);
}
