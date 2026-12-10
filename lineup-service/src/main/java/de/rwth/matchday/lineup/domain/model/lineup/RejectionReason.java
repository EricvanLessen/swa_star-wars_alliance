package de.rwth.matchday.lineup.domain.model.lineup;

import de.rwth.matchday.lineup.domain.model.exception.InvalidRejectionReasonException;

/**
 * Value Object
 */
public record RejectionReason(String value) {
    public static final int MAX_LENGTH = 500;

    public RejectionReason {
        if (value == null || value.isBlank() || value.strip().length() > MAX_LENGTH) {
            throw new InvalidRejectionReasonException(MAX_LENGTH);
        }
        value = value.strip();
    }
}
