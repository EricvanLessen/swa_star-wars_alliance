package de.rwth.matchday.lineup.domain.model.lineup;

import java.util.Objects;
import java.util.UUID;

/**
 * Value Object
 */
public record LineupId(UUID lineupId) {

    public LineupId {
        Objects.requireNonNull(lineupId, "lineupId must not be null");
    }

    public LineupId() {
        this(UUID.randomUUID());
    }

    public LineupId(String lineupId) {
        this(UUID.fromString(lineupId));
    }

    @Override
    public String toString() {
        return lineupId.toString();
    }
}
