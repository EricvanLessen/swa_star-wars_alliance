package de.rwth.matchday.ranking.domain.model.ranking;

import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.team.TeamId;

import java.time.Instant;
import java.util.List;

/**
 * Domain Event - the internal player ranking of a team changed because of a (corrected) match result.
 * Carries the whole ranking (event-carried state transfer), so lineup-service does not have to call back.
 *
 * @param matchId the confirmed result that triggered the update
 */
public record PlayerRankingUpdated(TeamId teamId, MatchId matchId, List<RankedPlayer> ranking, Instant updatedAt) {

    public PlayerRankingUpdated {
        ranking = List.copyOf(ranking);
    }
}
