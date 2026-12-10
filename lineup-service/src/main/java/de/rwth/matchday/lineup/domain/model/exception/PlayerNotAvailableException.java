package de.rwth.matchday.lineup.domain.model.exception;

import de.rwth.matchday.common.exceptions.BusinessRuleViolation;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;

// R3: only players that declared to be available can be lined up
public class PlayerNotAvailableException extends BusinessRuleViolation {
    public PlayerNotAvailableException(PlayerId playerId) {
        super("Der Spieler " + playerId + " hat sich für dieses Spiel nicht verfügbar gemeldet.", "PLAYER_NOT_AVAILABLE_EXCEPTION");
    }
}
