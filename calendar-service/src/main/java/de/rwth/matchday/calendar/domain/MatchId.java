package de.rwth.matchday.calendar.domain;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public record MatchId(UUID value) {
    public MatchId {
        if (value == null) throw new IllegalArgumentException("matchId is required");
    }

    public MatchId() {
        this(UUID.randomUUID());
    }

    /** Deterministically derives a stable UUID from the normalized natural FixtureKey. */
    public static MatchId fromKey(FixtureKey key) {
        if (key == null) throw new IllegalArgumentException("fixtureKey is required");
        UUID deterministic = UUID.nameUUIDFromBytes(
                key.canonicalString().getBytes(StandardCharsets.UTF_8));
        return new MatchId(deterministic);
    }
}