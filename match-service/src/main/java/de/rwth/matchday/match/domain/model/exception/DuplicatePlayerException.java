package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;

public class DuplicatePlayerException extends InvalidStateException {
    public <T> DuplicatePlayerException(T player) {
        super("Derselbe Spieler kann nicht doppelt im Spiel aufgelistet werden! Betroffener Spieler + " +player, "DUPLICATE_PLAYER_EXCEPTION");
    }
}
