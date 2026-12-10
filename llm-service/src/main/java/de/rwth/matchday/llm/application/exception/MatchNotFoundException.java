package de.rwth.matchday.llm.application.exception;

import de.rwth.matchday.llm.domain.exception.NotFoundException;

import java.util.UUID;

public class MatchNotFoundException extends NotFoundException {
    public MatchNotFoundException(UUID matchId) {
        super("Das Spiel mit der Id " + matchId + " konnte nicht gefunden werden.", "MATCH_NOT_FOUND_EXCEPTION");
    }
}
