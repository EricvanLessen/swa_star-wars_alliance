package de.rwth.matchday.lineup.application.exception;

/**
 * A synchronous collaborator (player-service, availability-service) could not be reached.
 * Not a domain exception: nothing is wrong with the request itself.
 */
public class ExternalServiceUnavailableException extends RuntimeException {
    private final String service;

    public ExternalServiceUnavailableException(String service, Throwable cause) {
        super("Der Dienst " + service + " ist nicht erreichbar.", cause);
        this.service = service;
    }

    public String service() {
        return service;
    }

    public String code() {
        return "EXTERNAL_SERVICE_UNAVAILABLE_EXCEPTION";
    }
}
