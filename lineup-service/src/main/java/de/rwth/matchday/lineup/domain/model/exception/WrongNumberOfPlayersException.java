package de.rwth.matchday.lineup.domain.model.exception;

import de.rwth.matchday.common.exceptions.BusinessRuleViolation;
import de.rwth.matchday.lineup.domain.model.team.MatchFormat;

// R2: the number of players is fixed by the match format
public class WrongNumberOfPlayersException extends BusinessRuleViolation {
    public WrongNumberOfPlayersException(MatchFormat format, int actual) {
        super("Für das Format " + format + " werden genau " + format.playerCount() + " Spieler benötigt, angegeben wurden " + actual + ".", "WRONG_NUMBER_OF_PLAYERS_EXCEPTION");
    }
}
