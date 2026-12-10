package de.rwth.matchday.lineup.domain.model.exception;

import de.rwth.matchday.common.exceptions.InvalidStateException;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.lineup.LineupStatus;

// only a planned lineup (PROPOSED or REVIEWED) can still be changed, so only such a lineup is worth checking
public class LineupNotOpenException extends InvalidStateException {
    public LineupNotOpenException(LineupId lineupId, LineupStatus status) {
        super("Die Aufstellung " + lineupId + " ist " + status + " und kann nicht mehr geändert werden, eine Prüfung ist daher nicht möglich.",
                "LINEUP_NOT_OPEN_EXCEPTION");
    }
}
