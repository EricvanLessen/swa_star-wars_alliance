package de.rwth.matchday.ranking.domain.model.ranking;

import de.rwth.matchday.ranking.domain.model.team.PlayerId;

/**
 * Value Object - one line of the internal player ranking.
 *
 * @param rank         1..n without gaps
 * @param previousRank rank before the latest change of the ranking, null if the player was not ranked before
 */
public record RankedPlayer(int rank, Integer previousRank, PlayerId playerId, PlayerBalance balance) {
}
