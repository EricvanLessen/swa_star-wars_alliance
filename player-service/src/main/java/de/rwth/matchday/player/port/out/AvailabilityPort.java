package de.rwth.matchday.player.port.out;

import de.rwth.matchday.player.domain.model.MatchId;
import de.rwth.matchday.player.domain.model.player.PlayerId;

import java.util.List;

public interface AvailabilityPort {
    List<PlayerId> getAvailablePlayersForMatch(MatchId matchId);
}
