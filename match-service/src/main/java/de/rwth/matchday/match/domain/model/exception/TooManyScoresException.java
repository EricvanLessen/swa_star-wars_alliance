package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;

public class TooManyScoresException extends InvalidStateException {
    public TooManyScoresException(int n) {
        super("In einem Spiel werden nicht mehr als " +n+ " Sätze gespielt. Mehr sind nicht möglich", "TOO_MANY_SCORES_IN_INDIVIDUAL_MATCH_EXCEPTION");
    }
}
