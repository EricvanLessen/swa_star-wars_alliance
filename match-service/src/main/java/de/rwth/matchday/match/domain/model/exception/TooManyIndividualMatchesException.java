package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;

public class TooManyIndividualMatchesException extends InvalidStateException {
    public TooManyIndividualMatchesException(int max, int given) {
        super("Ein Match hat höchstens " + max + " einzelne Spiele. Gerade gegeben:" + given, "TOO_MANY_INDIVIDUAL_MATCHES_IN_MATCH");
    }
}
