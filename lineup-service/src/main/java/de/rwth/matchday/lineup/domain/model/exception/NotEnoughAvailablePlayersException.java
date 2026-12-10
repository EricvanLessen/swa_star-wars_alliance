package de.rwth.matchday.lineup.domain.model.exception;

import de.rwth.matchday.common.exceptions.BusinessRuleViolation;
import de.rwth.matchday.lineup.domain.model.team.MatchFormat;

public class NotEnoughAvailablePlayersException extends BusinessRuleViolation {
    public NotEnoughAvailablePlayersException(MatchFormat format, int available) {
        super("Für das Format " + format + " werden " + format.playerCount() + " verfügbare Spieler benötigt, es sind aber nur " + available + " verfügbar.", "NOT_ENOUGH_AVAILABLE_PLAYERS_EXCEPTION");
    }
}
