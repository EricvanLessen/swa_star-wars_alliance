package de.rwth.matchday.lineup.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;
import de.rwth.matchday.lineup.domain.model.lineup.LineupStatus;

// R6: PROPOSED -> REVIEWED -> CONFIRMED, PROPOSED/REVIEWED -> REJECTED
public class IllegalLineupTransitionException extends InvalidStateException {
    public IllegalLineupTransitionException(LineupStatus from, LineupStatus to) {
        super("Die Aufstellung kann nicht von " + from + " nach " + to + " wechseln.", "ILLEGAL_LINEUP_TRANSITION_EXCEPTION");
    }
}
