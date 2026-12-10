package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;

public class MatchResultNotDecidedException extends InvalidStateException {
    public MatchResultNotDecidedException() {
        super("Das Match ist noch nicht entschieden! Das Ergebnis kann noch nicht bestätigt werden.", "MATCH_RESULT_NOT_DECIDED_EXCEPTION");
    }
}
