package de.rwth.matchday.player.application.exception;

import de.rwth.matchday.player.domain.model.player.PlayerId;

public class PlayerIsInactiveException extends IllegalStateException {
    public PlayerIsInactiveException(PlayerId playerId) {
        super("Der Spieler " +playerId+" ist passiv. Deswegen kann er keinem Team hinzugefügt werden");
    }
}
