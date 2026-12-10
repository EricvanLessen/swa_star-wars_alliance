package de.rwth.matchday.player.port.out;

import de.rwth.matchday.player.domain.model.player.Player;

public interface PlayerCreatedPublisher {
    void publishPlayerCreated(Player player);
}
