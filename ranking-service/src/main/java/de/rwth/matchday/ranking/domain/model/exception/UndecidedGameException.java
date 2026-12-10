package de.rwth.matchday.ranking.domain.model.exception;

import de.rwth.matchday.ranking.domain.exception.BusinessRuleViolation;

// the winner of a game is the side that won more sets - without one the game cannot be counted
public class UndecidedGameException extends BusinessRuleViolation {
    public UndecidedGameException(String detail) {
        super("Spiel ohne Sieger: " + detail, "UNDECIDED_GAME_EXCEPTION");
    }
}
