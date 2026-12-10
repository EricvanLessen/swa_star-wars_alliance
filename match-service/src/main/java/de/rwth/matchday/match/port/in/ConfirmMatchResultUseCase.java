package de.rwth.matchday.match.port.in;

import de.rwth.matchday.match.domain.model.match.Match;
import de.rwth.matchday.match.domain.model.match.MatchId;

public interface ConfirmMatchResultUseCase {
    public Match confirmResult(MatchId matchId);
}
