package de.rwth.matchday.llm.domain.model.exception;

import de.rwth.matchday.llm.domain.exception.DomainException;

/**
 * The language model answered, but not in a usable way. Not the client's fault -> 502 Bad Gateway.
 */
public class InvalidModelAnswerException extends DomainException {
    public InvalidModelAnswerException(String message) {
        super("INVALID_MODEL_ANSWER_EXCEPTION", message);
    }
}
