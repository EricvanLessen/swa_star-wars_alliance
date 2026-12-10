package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;

public class NotEnoughDoublesException extends InvalidStateException {
    public NotEnoughDoublesException(int needed, int current) {
        super("Bei dem Match sind nicht genug Doppel angegeben oder stehen nicht alle am Anfang: " + current + ", es werden " + needed +" benötigt.", "NOT_ENOUGH_DOUBLES_IN_MATCH");
    }
}
