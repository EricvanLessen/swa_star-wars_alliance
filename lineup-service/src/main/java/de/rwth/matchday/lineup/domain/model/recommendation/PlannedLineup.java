package de.rwth.matchday.lineup.domain.model.recommendation;

import de.rwth.matchday.lineup.domain.model.lineup.LineupComposition;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;

/**
 * Value Object - snapshot of the lineup that is checked. A snapshot because the result of the check has to stay
 * comprehensible even if the lineup is rejected and proposed again later.
 */
public record PlannedLineup(LineupId lineupId, LineupComposition composition) {
}
