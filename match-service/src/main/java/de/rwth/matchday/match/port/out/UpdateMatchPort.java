package de.rwth.matchday.match.port.out;

import de.rwth.matchday.match.domain.model.match.Match;
import de.rwth.matchday.match.domain.model.match.MatchId;

public interface UpdateMatchPort {
    public MatchId saveMatch(Match Match);
}
