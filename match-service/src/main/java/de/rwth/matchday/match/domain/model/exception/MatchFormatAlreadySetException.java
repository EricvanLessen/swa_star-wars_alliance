package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;

public class MatchFormatAlreadySetException extends InvalidStateException {
    public MatchFormatAlreadySetException() {
        super("Das Spielformat des Matches wurde bereits festgelegt. Das kann nicht mehr geändert werden!", "MATCH_FORMAT_ALREADY_SET_EXCEPTION");
    }
}
