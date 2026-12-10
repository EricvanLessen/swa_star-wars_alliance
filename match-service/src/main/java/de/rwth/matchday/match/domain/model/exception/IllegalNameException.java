package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.BusinessRuleViolation;

public class IllegalNameException extends BusinessRuleViolation {
    public IllegalNameException() {
        super("kein valider Name wurde übergeben!", "ILLEGAL_NAME_EXCEPTION");
    }
}
