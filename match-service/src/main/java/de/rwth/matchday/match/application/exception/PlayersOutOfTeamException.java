package de.rwth.matchday.match.application.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;
import de.rwth.matchday.match.domain.model.individualmatch.Player;

import java.util.Arrays;
import java.util.List;

public class PlayersOutOfTeamException extends InvalidStateException {
    public PlayersOutOfTeamException(List<Player> players) {
        super("Kein Spieler außerhalb der spielenden Mannschaft ist erlaubt! Unerlaubte Spieler: " + Arrays.toString(players.toArray()), "NPLAYERS_OUT_OF_TEAM_EXCEPTION");
    }
}
