package de.rwth.matchday.player.application.exception;

import de.rwth.matchday.player.domain.exception.InvalidStateException;
import de.rwth.matchday.player.domain.model.player.PlayerId;
import de.rwth.matchday.player.domain.model.team.TeamId;

public class PlayerNotInTeamException extends InvalidStateException {

    public PlayerNotInTeamException(PlayerId playerId, TeamId teamId) {
        super("Der Spieler "+playerId+" ist nicht in dem Team "+teamId, "PLAYER_NOT_IN_TEAM_EXCEPTION");
    }
}
