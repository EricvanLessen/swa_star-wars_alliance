package de.rwth.matchday.player.domain.exception;

import de.rwth.matchday.player.domain.exception.DomainException;

//Invalid state for a given Object.
public class InvalidStateException extends DomainException {
    public InvalidStateException(String message, String code) {
        super(message, code);
    }
}
