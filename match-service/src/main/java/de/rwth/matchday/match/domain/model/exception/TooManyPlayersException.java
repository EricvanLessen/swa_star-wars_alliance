package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;
import de.rwth.matchday.match.domain.model.individualmatch.MatchType;

public class TooManyPlayersException extends InvalidStateException {
    public TooManyPlayersException(MatchType type) {
        super("Ein "+ type +" kann nur von "+ type.playersPerSide() +" Spielern gespielt werden! Es kann kein weiterer Spieler hinzugefügt werden! ", "TOO_MANY_PLAYERS_IN_INDIVIDUAL_MATCH_EXCEPTION");
    }
}
