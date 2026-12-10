package de.rwth.matchday.lineup.domain.model.recommendation;

import de.rwth.matchday.lineup.domain.model.team.PlayerId;

/**
 * Value Object - a singles position (1..n) where the suggestion differs from the planned lineup.
 */
public record PositionChange(int position, PlayerId plannedPlayer, PlayerId suggestedPlayer) {
}
