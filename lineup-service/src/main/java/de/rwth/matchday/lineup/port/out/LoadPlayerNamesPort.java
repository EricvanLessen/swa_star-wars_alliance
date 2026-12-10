package de.rwth.matchday.lineup.port.out;

import de.rwth.matchday.lineup.domain.model.team.PlayerId;

import java.util.Collection;
import java.util.Map;

public interface LoadPlayerNamesPort {

    /**
     * Best effort: players whose name cannot be loaded are missing in the result.
     */
    Map<PlayerId, String> loadPlayerNames(Collection<PlayerId> playerIds);
}
