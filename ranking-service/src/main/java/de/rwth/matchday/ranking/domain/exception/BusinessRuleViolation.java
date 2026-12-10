package de.rwth.matchday.ranking.domain.exception;

//violated business rule of an Object/Class
public class BusinessRuleViolation extends DomainException {
    // same call style as in match-/player-service: (message, code) - forwarded in the right order
    public BusinessRuleViolation(String message, String code) {
        super(code, message);
    }
}
