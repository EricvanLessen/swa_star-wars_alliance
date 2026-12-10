package de.rwth.matchday.lineup.domain.model.availability;

import de.rwth.matchday.lineup.domain.model.team.PlayerId;

import java.util.Set;

/**
 * Value Object - who declared to be available for a match.
 * {@link #unknown()} is used as long as no availability context is connected: every squad member counts as available.
 */
public record Availability(boolean known, Set<PlayerId> availablePlayers) {

    public Availability {
        availablePlayers = availablePlayers == null ? Set.of() : Set.copyOf(availablePlayers);
    }

    public static Availability unknown() {
        return new Availability(false, Set.of());
    }

    public static Availability of(Set<PlayerId> availablePlayers) {
        return new Availability(true, availablePlayers);
    }

    public boolean isAvailable(PlayerId playerId) {
        return !known || availablePlayers.contains(playerId);
    }
}
