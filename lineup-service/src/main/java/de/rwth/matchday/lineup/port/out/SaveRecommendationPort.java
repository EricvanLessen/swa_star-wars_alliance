package de.rwth.matchday.lineup.port.out;

import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;

public interface SaveRecommendationPort {

    void saveRecommendation(LineupRecommendation recommendation);
}
