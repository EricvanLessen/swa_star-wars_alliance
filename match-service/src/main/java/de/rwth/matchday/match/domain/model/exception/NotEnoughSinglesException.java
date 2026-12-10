package de.rwth.matchday.match.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;

public class NotEnoughSinglesException extends InvalidStateException {

    public NotEnoughSinglesException(int needed, short slot) {
        super("An dem Spiel Slot "+ slot +" ist kein Einzel angegeben. Ab Slot" + needed+ " werden nur einzel angegeben. Davor stehen Doppel!", "NOT_ENOUGH_SINGLES_IN_MATCH_EXCEPTION");
    }
}
