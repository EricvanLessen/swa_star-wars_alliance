package de.rwth.matchday.lineup.domain.model.exception;

import de.rwth.matchday.common.exceptions.DomainException;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.common.exceptions.BusinessRuleViolation;

// R3: a player can only take one singles position
public class DuplicatePlayerException extends BusinessRuleViolation {
    public DuplicatePlayerException(PlayerId playerId) {
        super("Derselbe Spieler kann nicht doppelt in der Aufstellung stehen! Betroffener Spieler: " + playerId, "DUPLICATE_PLAYER_EXCEPTION");
    }
}
