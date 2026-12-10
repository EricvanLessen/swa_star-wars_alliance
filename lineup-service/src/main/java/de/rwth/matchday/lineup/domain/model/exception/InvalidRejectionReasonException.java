package de.rwth.matchday.lineup.domain.model.exception;


import de.rwth.matchday.common.exceptions.BusinessRuleViolation;

public class InvalidRejectionReasonException extends BusinessRuleViolation {
    public InvalidRejectionReasonException(int maxLength) {
        super("Eine Ablehnung braucht eine Begründung mit höchstens " + maxLength + " Zeichen.", "INVALID_REJECTION_REASON_EXCEPTION");
    }
}
