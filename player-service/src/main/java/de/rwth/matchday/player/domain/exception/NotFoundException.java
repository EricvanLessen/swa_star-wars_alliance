package de.rwth.matchday.player.domain.exception;
//Ressource does not exist
public class NotFoundException extends DomainException {
    public NotFoundException(String message, String code) {
        super(message, code);
    }
}
