package de.rwth.matchday.match.port.in;

import de.rwth.matchday.match.domain.model.match.Match;
import de.rwth.matchday.match.domain.model.match.MatchId;
import de.rwth.matchday.match.domain.model.match.MatchResult;

public interface WalkoverMatchUseCase {
    public Match walkoverMatch(MatchId matchId, MatchResult matchResult);
}
