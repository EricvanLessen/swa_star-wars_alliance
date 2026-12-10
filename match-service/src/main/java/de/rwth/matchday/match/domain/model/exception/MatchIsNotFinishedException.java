package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;

public class MatchIsNotFinishedException extends InvalidStateException {

    public MatchIsNotFinishedException() {
        super("Die Sätze in diesem Spiel lassen keinen Gewinner feststellen.", "INDIVIDUAL_MATCH_IS_NOT_FINISHED_EXCEPTION");
    }
}
