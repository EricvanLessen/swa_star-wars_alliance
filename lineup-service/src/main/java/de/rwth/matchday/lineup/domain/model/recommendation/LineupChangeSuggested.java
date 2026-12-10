package de.rwth.matchday.lineup.domain.model.recommendation;

import de.rwth.matchday.lineup.domain.model.lineup.LineupComposition;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.team.TeamId;

import java.time.Instant;
import java.util.List;

/**
 * Domain Event - checking a planned lineup suggested other singles positions. The captain decides whether to
 * reject the planned lineup and propose the suggestion (the four-eyes workflow R6 stays unchanged).
 *
 * @param triggeringMatchId the played match whose result updated the ranking, null if the captain asked
 */
public record LineupChangeSuggested(RecommendationId recommendationId, LineupId lineupId, MatchId matchId,
                                    TeamId teamId, RecommendationTrigger trigger, MatchId triggeringMatchId,
                                    RecommendationSource source, List<PositionChange> changes,
                                    LineupComposition suggestion, String rationale, Instant suggestedAt) {
}
