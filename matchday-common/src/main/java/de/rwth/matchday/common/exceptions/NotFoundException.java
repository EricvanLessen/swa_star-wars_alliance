package de.rwth.matchday.common.exceptions;
//Ressource does not exist
public class NotFoundException extends DomainException {
    public NotFoundException(String message, String code) {
        super(message, code);
    }
}
