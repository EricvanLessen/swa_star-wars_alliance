package de.rwth.matchday.lineup.domain.model.recommendation;

import java.util.Objects;
import java.util.UUID;

/**
 * Value Object
 */
public record RecommendationId(UUID recommendationId) {

    public RecommendationId {
        Objects.requireNonNull(recommendationId, "recommendationId must not be null");
    }

    public RecommendationId() {
        this(UUID.randomUUID());
    }

    public RecommendationId(String recommendationId) {
        this(UUID.fromString(recommendationId));
    }

    @Override
    public String toString() {
        return recommendationId.toString();
    }
}
