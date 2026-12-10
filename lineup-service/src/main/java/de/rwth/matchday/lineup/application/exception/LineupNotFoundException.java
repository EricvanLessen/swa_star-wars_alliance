package de.rwth.matchday.lineup.application.exception;

import de.rwth.matchday.common.exceptions.DomainException;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;

import de.rwth.matchday.common.exceptions.NotFoundException;

public class LineupNotFoundException extends NotFoundException {
    public LineupNotFoundException(LineupId lineupId) {
        super("Die Aufstellung mit der Id " + lineupId + " konnte nicht gefunden werden.", "LINEUP_NOT_FOUND_EXCEPTION");
    }
}
