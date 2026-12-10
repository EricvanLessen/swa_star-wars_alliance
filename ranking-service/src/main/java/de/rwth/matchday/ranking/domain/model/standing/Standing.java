package de.rwth.matchday.ranking.domain.model.standing;

import de.rwth.matchday.ranking.domain.model.team.TeamId;

/**
 * Value Object - one line of the internal club-team standings of a season, not an official league table.
 * Points follow the documented demo rule: win = 2, draw = 1, loss = 0. Teams with equal points share a rank.
 */
public record Standing(TeamId teamId, int played, int wins, int draws, int losses, int points, int rank) {
}
