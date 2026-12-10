package de.rwth.matchday.lineup.domain.model.ranking;

import de.rwth.matchday.lineup.domain.model.team.PlayerId;

import java.util.Objects;

/**
 * Value Object - one player in the internal ranking: rank and Bilanz (won:lost games) of the counted matches.
 */
public record PlayerRankingEntry(int rank, PlayerId playerId, int singlesWins, int singlesLosses,
                                 int doublesWins, int doublesLosses) {

    public PlayerRankingEntry {
        Objects.requireNonNull(playerId, "playerId must not be null");
    }

    public int singlesBalance() {
        return singlesWins - singlesLosses;
    }
}
