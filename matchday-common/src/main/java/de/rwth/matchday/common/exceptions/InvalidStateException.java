package de.rwth.matchday.common.exceptions;
//Invalid state for a given Object.
public class InvalidStateException extends DomainException {
    public InvalidStateException(String message, String code) {
        super(message, code);
    }
}
