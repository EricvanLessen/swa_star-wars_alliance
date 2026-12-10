package de.rwth.matchday.lineup.port.in;

import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;

import java.util.List;

public interface GetLineupRecommendationQuery {

    LineupRecommendation getRecommendation(RecommendationId recommendationId);

    /**
     * all checks of a planned lineup (on request and after ranking updates), oldest first
     */
    List<LineupRecommendation> getRecommendationsForLineup(LineupId lineupId);
}
