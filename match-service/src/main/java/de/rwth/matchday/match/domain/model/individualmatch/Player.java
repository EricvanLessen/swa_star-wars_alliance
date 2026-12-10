package de.rwth.matchday.match.domain.model.individualmatch;

import java.util.UUID;

/**
 * Value Object
 */
public record Player(UUID playerId) {
    public Player() {
        this(UUID.randomUUID());
    }

    public Player(String playerId) {
        this(UUID.fromString(playerId));
    }

    @Override
    public String toString() {
        return playerId.toString();
    }
}
