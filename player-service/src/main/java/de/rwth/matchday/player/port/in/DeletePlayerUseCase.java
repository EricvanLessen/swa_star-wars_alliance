package de.rwth.matchday.player.port.in;

import de.rwth.matchday.player.domain.model.player.Player;
import de.rwth.matchday.player.domain.model.player.PlayerId;

public interface DeletePlayerUseCase {
    Player deletePlayer(PlayerId id);
}
