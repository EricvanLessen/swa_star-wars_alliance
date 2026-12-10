package de.rwth.matchday.player.port.in;

import de.rwth.matchday.player.domain.model.MatchId;
import de.rwth.matchday.player.domain.model.player.Player;

import java.util.List;

public interface PlayerEligibleForUseCase {
    public List<Player> eligibleFor(MatchId matchId);
}
