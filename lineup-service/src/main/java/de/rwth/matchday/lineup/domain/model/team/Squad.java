package de.rwth.matchday.lineup.domain.model.team;

import java.util.List;
import java.util.Objects;

/**
 * Value Object - lineup's view of a team (translated from the player-service team, anti-corruption layer).
 * The order of the members is the order maintained in player-service and is used as the fallback ranking.
 */
public record Squad(TeamId teamId, MatchFormat format, List<PlayerId> members) {

    public Squad {
        Objects.requireNonNull(teamId, "teamId must not be null");
        Objects.requireNonNull(format, "format must not be null");
        members = members == null ? List.of() : List.copyOf(members);
    }

    public boolean contains(PlayerId playerId) {
        return members.contains(playerId);
    }
}
