package de.rwth.matchday.lineup.domain.model.lineup;

import de.rwth.matchday.lineup.domain.model.team.PlayerId;

import java.util.List;

/**
 * Value Object - who plays where.
 * singles: position 1..n is the list index + 1 (R4). doubles: n/2 pairs (R5).
 * Whether a composition is valid for a team and a match is decided by {@link de.rwth.matchday.lineup.domain.service.LineupRules}.
 */
public record LineupComposition(List<PlayerId> singles, List<DoublesPair> doubles) {

    public LineupComposition {
        singles = singles == null ? List.of() : List.copyOf(singles);
        doubles = doubles == null ? List.of() : List.copyOf(doubles);
    }
}
