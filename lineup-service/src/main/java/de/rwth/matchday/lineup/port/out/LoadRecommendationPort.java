package de.rwth.matchday.lineup.port.out;

import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;

import java.util.List;

public interface LoadRecommendationPort {

    /**
     * @return the recommendation or null if it does not exist
     */
    LineupRecommendation loadRecommendation(RecommendationId recommendationId);

    List<LineupRecommendation> loadPendingRecommendations();

    /**
     * checks of a planned lineup, oldest first
     */
    List<LineupRecommendation> loadRecommendationsForLineup(LineupId lineupId);
}
