package de.rwth.matchday.lineup.adapter.out.ranking;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRanking;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRankingEntry;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.TeamId;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * JSON contract of ranking-service: body of GET /rankings/teams/{teamId}/players and data of PlayerRankingUpdatedEvent.
 * Only the fields lineup-service needs are mapped, the rest is ignored (tolerant reader).
 */
public final class RankingMessages {

    private RankingMessages() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RankingEntryBody(int rank, UUID playerId, int singlesWins, int singlesLosses,
                                   int doublesWins, int doublesLosses) {
    }

    /**
     * @param matchId only set in PlayerRankingUpdatedEvent: the played match whose result updated the ranking
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PlayerRankingBody(UUID teamId, UUID matchId, List<RankingEntryBody> ranking) {

        public PlayerRanking toRanking(TeamId teamId) {
            List<PlayerRankingEntry> entries = ranking == null ? List.of() : ranking.stream()
                    .filter(Objects::nonNull)
                    .filter(entry -> entry.playerId() != null)
                    .map(entry -> new PlayerRankingEntry(entry.rank(), new PlayerId(entry.playerId()), entry.singlesWins(),
                            entry.singlesLosses(), entry.doublesWins(), entry.doublesLosses()))
                    .toList();
            return new PlayerRanking(teamId, entries);
        }
    }
}
