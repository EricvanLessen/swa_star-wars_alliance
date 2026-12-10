package de.rwth.matchday.lineup.domain.model.exception;

import de.rwth.matchday.common.exceptions.BusinessRuleViolation;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;

// R6: only members of the team take part in the proposal/review/confirmation workflow
public class NotATeamMemberException extends BusinessRuleViolation {
    public NotATeamMemberException(PlayerId playerId, String action) {
        super("Der Spieler " + playerId + " ist kein Mitglied der Mannschaft und darf die Aufstellung nicht " + action + ".", "NOT_A_TEAM_MEMBER_EXCEPTION");
    }
}
