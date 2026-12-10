package de.rwth.matchday.lineup.adapter.out.persistence;

import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationStatus;
import de.rwth.matchday.lineup.port.out.LoadRecommendationPort;
import de.rwth.matchday.lineup.port.out.SaveRecommendationPort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * In-memory persistence (no database yet, Exercise 4/5).
 */
@Repository
@Profile("mockup")
public class RecommendationRepositoryMockup implements LoadRecommendationPort, SaveRecommendationPort {

    private final ConcurrentMap<RecommendationId, LineupRecommendation> recommendations = new ConcurrentHashMap<>();

    @Override
    public LineupRecommendation loadRecommendation(RecommendationId recommendationId) {
        return recommendations.get(recommendationId);
    }

    @Override
    public List<LineupRecommendation> loadPendingRecommendations() {
        return recommendations.values().stream()
                .filter(recommendation -> recommendation.getStatus() == RecommendationStatus.PENDING)
                .toList();
    }

    @Override
    public List<LineupRecommendation> loadRecommendationsForLineup(LineupId lineupId) {
        return recommendations.values().stream()
                .filter(recommendation -> recommendation.getPlanned() != null && recommendation.getPlanned().lineupId().equals(lineupId))
                .sorted(Comparator.comparing(LineupRecommendation::getRequestedAt))
                .toList();
    }

    @Override
    public void saveRecommendation(LineupRecommendation recommendation) {
        recommendations.put(recommendation.getId(), recommendation);
    }
}
