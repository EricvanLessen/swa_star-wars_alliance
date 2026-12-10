package de.rwth.matchday.llm.domain.exception;

//Ressource does not exist
public class NotFoundException extends DomainException {
    // same call style as in match-/player-service: (message, code) - forwarded in the right order
    public NotFoundException(String message, String code) {
        super(code, message);
    }
}
