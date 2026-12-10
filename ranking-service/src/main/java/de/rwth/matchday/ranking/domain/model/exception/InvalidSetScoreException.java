package de.rwth.matchday.ranking.domain.model.exception;

import de.rwth.matchday.ranking.domain.exception.BusinessRuleViolation;

// a set score must be "own:opponent" points of a finished table tennis set (11:x with 2 points lead, after 10:10 exactly 2)
public class InvalidSetScoreException extends BusinessRuleViolation {
    public InvalidSetScoreException(String setScore) {
        super("Ungültiger Satz '" + setScore + "': erwartet wird 'eigene Punkte:gegnerische Punkte' eines beendeten Satzes, z. B. 11:8 oder 12:10.", "INVALID_SET_SCORE_EXCEPTION");
    }
}
