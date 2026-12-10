package de.rwth.matchday.player.domain.exception;
//Root Exception for my Domain
public class DomainException extends RuntimeException {
    private final String code;
    public DomainException(String code, String message) {
        super(message);
        this.code = code;
    }
    public String code() {return code;}
}
