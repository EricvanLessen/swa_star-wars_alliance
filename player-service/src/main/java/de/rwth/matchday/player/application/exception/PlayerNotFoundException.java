package de.rwth.matchday.player.application.exception;

import de.rwth.matchday.player.domain.exception.NotFoundException;
import de.rwth.matchday.player.domain.model.player.PlayerId;

public class PlayerNotFoundException extends NotFoundException {
    public PlayerNotFoundException(PlayerId playerId) {
        super("Spieler konnte nicht gefunden werden: "+ playerId, "PLAYER_NOT_FOUND_EXCEPTION");
    }
}
