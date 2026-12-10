package de.rwth.matchday.ranking.domain.model.exception;

import de.rwth.matchday.ranking.domain.exception.BusinessRuleViolation;

// a single is played by exactly one own player, a double by exactly two different own players
public class InvalidGamePlayersException extends BusinessRuleViolation {
    public InvalidGamePlayersException(String detail) {
        super("Ungültige Spieler: " + detail, "INVALID_GAME_PLAYERS_EXCEPTION");
    }
}
