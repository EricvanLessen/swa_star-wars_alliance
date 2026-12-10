package de.rwth.matchday.ranking.adapter.out.persistence;

import de.rwth.matchday.ranking.domain.model.ranking.TeamPlayerRanking;
import de.rwth.matchday.ranking.domain.model.team.TeamId;
import de.rwth.matchday.ranking.port.out.LoadPlayerRankingPort;
import de.rwth.matchday.ranking.port.out.SavePlayerRankingPort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * In-memory persistence (no database yet).
 * Stores and returns copies like a database would, so a reader never sees a ranking that is being changed.
 */
@Repository
@Profile("mockup")
public class PlayerRankingRepositoryMockup implements LoadPlayerRankingPort, SavePlayerRankingPort {

    private final ConcurrentMap<TeamId, TeamPlayerRanking> rankings = new ConcurrentHashMap<>();

    @Override
    public TeamPlayerRanking loadPlayerRanking(TeamId teamId) {
        TeamPlayerRanking ranking = rankings.get(teamId);
        return ranking == null ? null : copy(ranking);
    }

    @Override
    public void savePlayerRanking(TeamPlayerRanking ranking) {
        rankings.put(ranking.getTeamId(), copy(ranking));
    }

    private static TeamPlayerRanking copy(TeamPlayerRanking ranking) {
        return new TeamPlayerRanking(ranking.getTeamId(), ranking.getGamesByMatch(), ranking.getPreviousRanks(), ranking.getUpdatedAt());
    }
}
