package de.rwth.matchday.match.port.out;

import de.rwth.matchday.match.domain.model.match.Match;

public interface FinalMatchResultChangedPublisher {
    public record MatchResultChangedInfo(Match oldMatch, Match newMatch){}
    void  publishFinalMatchResultChanged(MatchResultChangedInfo info);
}
