package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.BusinessRuleViolation;
import de.rwth.matchday.match.domain.model.individualmatch.MatchType;

public class InvalidPlayerListSizeException extends BusinessRuleViolation {

    public InvalidPlayerListSizeException(MatchType type, int n) {
        super("Ein "+ type +" kann nicht von mehr oder weniger als "+ type.playersPerSide() +" Spielern gespielt werden! gegebene Anzahl: " + n, "INVALID_PLAYER_LIST_SIZE_IN_INDIVIDUAL_MATCH_EXCEPTION");
    }
}
