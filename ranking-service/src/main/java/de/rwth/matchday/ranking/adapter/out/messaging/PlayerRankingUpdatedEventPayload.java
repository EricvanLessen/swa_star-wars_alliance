package de.rwth.matchday.ranking.adapter.out.messaging;

import de.rwth.matchday.ranking.domain.model.ranking.PlayerRankingUpdated;
import de.rwth.matchday.ranking.domain.model.ranking.RankedPlayer;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Published language of the ranking context (data of a PlayerRankingUpdatedEvent message).
 * Plain JSON types only - consumers must not depend on ranking's domain classes.
 *
 * @param matchId the confirmed result that triggered the update
 */
public record PlayerRankingUpdatedEventPayload(UUID teamId, UUID matchId, Instant updatedAt, List<RankedPlayerPayload> ranking) {

    /**
     * @param previousRank null if the player was not ranked before the update
     */
    public record RankedPlayerPayload(int rank, Integer previousRank, UUID playerId,
                                      int singlesWins, int singlesLosses, int doublesWins, int doublesLosses) {

        static RankedPlayerPayload from(RankedPlayer player) {
            return new RankedPlayerPayload(player.rank(), player.previousRank(), player.playerId().playerId(),
                    player.balance().singlesWins(), player.balance().singlesLosses(),
                    player.balance().doublesWins(), player.balance().doublesLosses());
        }
    }

    public static PlayerRankingUpdatedEventPayload from(PlayerRankingUpdated event) {
        return new PlayerRankingUpdatedEventPayload(event.teamId().teamId(), event.matchId().matchId(), event.updatedAt(),
                event.ranking().stream().map(RankedPlayerPayload::from).toList());
    }
}
