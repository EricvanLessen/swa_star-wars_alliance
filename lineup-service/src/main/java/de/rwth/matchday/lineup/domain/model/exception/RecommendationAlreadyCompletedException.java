package de.rwth.matchday.lineup.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;

public class RecommendationAlreadyCompletedException extends InvalidStateException {
    public RecommendationAlreadyCompletedException(RecommendationId id) {
        super("Die Empfehlung " + id + " ist bereits abgeschlossen.", "RECOMMENDATION_ALREADY_COMPLETED_EXCEPTION");
    }
}
