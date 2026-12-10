package de.rwth.matchday.lineup.domain.model.exception;

import de.rwth.matchday.common.exceptions.BusinessRuleViolation;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.TeamId;

// R3: only members of the team can be lined up
public class PlayerNotInSquadException extends BusinessRuleViolation {
    public PlayerNotInSquadException(PlayerId playerId, TeamId teamId) {
        super("Der Spieler " + playerId + " gehört nicht zur Mannschaft " + teamId + ".", "PLAYER_NOT_IN_SQUAD_EXCEPTION");
    }
}
