package de.rwth.matchday.ranking.domain.model.team;

import java.util.Objects;
import java.util.UUID;

/**
 * Value Object
 */
public record TeamId(UUID teamId) {

    public TeamId {
        Objects.requireNonNull(teamId, "teamId must not be null");
    }

    public TeamId() {
        this(UUID.randomUUID());
    }

    public TeamId(String teamId) {
        this(UUID.fromString(teamId));
    }

    @Override
    public String toString() {
        return teamId.toString();
    }
}
