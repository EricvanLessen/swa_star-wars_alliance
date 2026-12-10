package de.rwth.matchday.ranking.domain.model.match;

import java.util.Objects;
import java.util.UUID;

/**
 * Value Object
 */
public record MatchId(UUID matchId) {

    public MatchId {
        Objects.requireNonNull(matchId, "matchId must not be null");
    }

    public MatchId() {
        this(UUID.randomUUID());
    }

    public MatchId(String matchId) {
        this(UUID.fromString(matchId));
    }

    @Override
    public String toString() {
        return matchId.toString();
    }
}
