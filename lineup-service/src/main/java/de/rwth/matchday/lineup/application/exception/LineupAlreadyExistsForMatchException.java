package de.rwth.matchday.lineup.application.exception;

import de.rwth.matchday.common.exceptions.DomainException;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.common.exceptions.InvalidStateException;

// R1: at most one lineup per match that is not rejected - spans several aggregates, therefore checked in the application service
public class LineupAlreadyExistsForMatchException extends InvalidStateException {
    public LineupAlreadyExistsForMatchException(MatchId matchId, LineupId existing) {
        super("Für das Match " + matchId + " existiert bereits die Aufstellung " + existing + ". Sie muss erst abgelehnt werden.", "LINEUP_ALREADY_EXISTS_FOR_MATCH_EXCEPTION");
    }
}
