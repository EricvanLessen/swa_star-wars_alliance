package de.rwth.matchday.match.application.exception;

import de.rwth.matchday.common.exceptions.NotFoundException;
import de.rwth.matchday.match.domain.model.match.MatchId;

public class MatchNotFoundException extends NotFoundException {

    public MatchNotFoundException(MatchId matchId) {
        super("Das Match konnte nicht gefunden werdn. Es existiert nicht: " + matchId, "MATCH_NOT_FOUND_EXCEPTION");
    }
}
