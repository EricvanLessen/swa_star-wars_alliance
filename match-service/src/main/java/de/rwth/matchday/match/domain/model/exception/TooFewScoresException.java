package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;

public class TooFewScoresException extends InvalidStateException {
    public TooFewScoresException(int needed, int given) {
        super("In einem Spiel werden final mindestens"+ needed +" Sätze gespielt. Dieses Spiel  hat jedoch nur" + given +" Sätze", "TOO_FEW_SCORES_IN_INDIVIDUAL_MATCH_EXCEPTION");
    }
}
