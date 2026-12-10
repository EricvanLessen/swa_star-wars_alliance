package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;

public class MatchIsCancelledException extends InvalidStateException {
    public MatchIsCancelledException() {
        super("Das Match wurde abgesagt! Es kann kein Ergebnis bestimmt werden.", "MATCH_CANCELLED_EXCEPTION");
    }
}
