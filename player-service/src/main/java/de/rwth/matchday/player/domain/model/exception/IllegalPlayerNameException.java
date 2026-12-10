package de.rwth.matchday.player.domain.model.exception;

import de.rwth.matchday.player.domain.exception.BusinessRuleViolation;

public class IllegalPlayerNameException extends BusinessRuleViolation {
    public IllegalPlayerNameException(String name) {
        super("Der Name "+name+" ist nicht zugelassen. Er entspricht nicht den Richtlinien!", "ILLEGAL_PLAYER_NAME_EXCEPTION");
    }
}
