package de.rwth.matchday.common.exceptions;

//violated business rule of an Object/Class
public class BusinessRuleViolation extends DomainException {
    public BusinessRuleViolation(String message, String code) {
        super(message, code);
    }
}
