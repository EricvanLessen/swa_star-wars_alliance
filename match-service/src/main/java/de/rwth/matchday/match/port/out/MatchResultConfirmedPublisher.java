package de.rwth.matchday.match.port.out;

import de.rwth.matchday.match.domain.model.match.Match;
import de.rwth.matchday.match.domain.model.match.MatchId;
import de.rwth.matchday.match.domain.model.match.MatchResult;

public interface MatchResultConfirmedPublisher {
    void publishMatchResultConfirmed(Match match);
}
