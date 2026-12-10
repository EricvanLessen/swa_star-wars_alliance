package de.rwth.matchday.ranking.domain.model.team;

import java.util.Objects;
import java.util.UUID;

/**
 * Value Object
 */
public record PlayerId(UUID playerId) {

    public PlayerId {
        Objects.requireNonNull(playerId, "playerId must not be null");
    }

    public PlayerId() {
        this(UUID.randomUUID());
    }

    public PlayerId(String playerId) {
        this(UUID.fromString(playerId));
    }

    @Override
    public String toString() {
        return playerId.toString();
    }
}
