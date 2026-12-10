package de.rwth.matchday.lineup.domain.model.ranking;

import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.TeamId;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Value Object - internal player ranking of a team, owned by the ranking context (Bilanz of the played games).
 * It is NOT the official Mannschaftsmeldung (WO E 4.1, Q-TTR): lineup-service only passes it to the AI service
 * as additional information, the captain decides.
 */
public record PlayerRanking(TeamId teamId, List<PlayerRankingEntry> entries) {

    public PlayerRanking {
        Objects.requireNonNull(teamId, "teamId must not be null");
        entries = entries == null ? List.of() : List.copyOf(entries);
    }

    public static PlayerRanking empty(TeamId teamId) {
        return new PlayerRanking(teamId, List.of());
    }

    /**
     * @return empty if the player has no counted game yet
     */
    public Optional<PlayerRankingEntry> entryOf(PlayerId playerId) {
        return entries.stream().filter(entry -> entry.playerId().equals(playerId)).findFirst();
    }
}
