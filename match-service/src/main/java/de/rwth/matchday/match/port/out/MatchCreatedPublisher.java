package de.rwth.matchday.match.port.out;

import de.rwth.matchday.match.domain.model.match.Match;

public interface MatchCreatedPublisher {
    void publishMatchCreated(Match match);
}
