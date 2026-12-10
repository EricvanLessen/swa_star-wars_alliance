package de.rwth.matchday.player.port.out;

import de.rwth.matchday.player.domain.model.player.Player;
import de.rwth.matchday.player.domain.model.player.PlayerId;

public interface DeletePlayerPort {
    Player deletePlayer(PlayerId id);
}
