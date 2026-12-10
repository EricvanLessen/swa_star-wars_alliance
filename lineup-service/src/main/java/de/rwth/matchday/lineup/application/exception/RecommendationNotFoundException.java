package de.rwth.matchday.lineup.application.exception;

import de.rwth.matchday.common.exceptions.DomainException;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import de.rwth.matchday.common.exceptions.NotFoundException;

public class RecommendationNotFoundException extends NotFoundException {
    public RecommendationNotFoundException(RecommendationId recommendationId) {
        super("Die Empfehlung mit der Id " + recommendationId + " konnte nicht gefunden werden.", "RECOMMENDATION_NOT_FOUND_EXCEPTION");
    }
}
