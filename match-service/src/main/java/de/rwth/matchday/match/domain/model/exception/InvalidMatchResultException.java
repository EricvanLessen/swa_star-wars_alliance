package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;

public class InvalidMatchResultException extends InvalidStateException {
    public InvalidMatchResultException( int wins, int losses, int max) {
        super("Bei diesem Match hat unser Team " + wins+ " mal gewonnen  und "+ losses+" mal verloren, es sind jeweils maximal "+ max + " Gewinne oder Niederlagen möglich. Dann ist das Match entschieden", "INVALID_MATCH_RESULT");
    }
}
