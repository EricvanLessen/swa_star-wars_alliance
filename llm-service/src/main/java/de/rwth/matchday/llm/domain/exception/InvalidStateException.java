package de.rwth.matchday.llm.domain.exception;

//Invalid state for a given Object.
public class InvalidStateException extends DomainException {
    // same call style as in match-/player-service: (message, code) - forwarded in the right order
    public InvalidStateException(String message, String code) {
        super(code, message);
    }
}
