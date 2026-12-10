package de.rwth.matchday.lineup.domain.model.lineup;

import de.rwth.matchday.lineup.domain.model.exception.InvalidDoublesException;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;

import java.util.List;

/**
 * Value Object - two different players forming one doubles.
 */
public record DoublesPair(PlayerId first, PlayerId second) {

    public DoublesPair {
        if (first == null || second == null) {
            throw new InvalidDoublesException("Ein Doppel besteht aus genau zwei Spielern.");
        }
        if (first.equals(second)) {
            throw new InvalidDoublesException("Ein Doppel braucht zwei verschiedene Spieler, " + first + " ist doppelt angegeben.");
        }
    }

    public static DoublesPair of(List<PlayerId> players) {
        if (players == null || players.size() != 2) {
            throw new InvalidDoublesException("Ein Doppel besteht aus genau zwei Spielern.");
        }
        return new DoublesPair(players.get(0), players.get(1));
    }

    public List<PlayerId> players() {
        return List.of(first, second);
    }
}
