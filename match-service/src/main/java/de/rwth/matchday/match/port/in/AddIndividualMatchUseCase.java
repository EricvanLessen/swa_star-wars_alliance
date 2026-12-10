package de.rwth.matchday.match.port.in;

import de.rwth.matchday.match.domain.model.individualmatch.IndividualMatch;
import de.rwth.matchday.match.domain.model.match.MatchId;

public interface AddIndividualMatchUseCase {
    public IndividualMatch addIndividualMatch(MatchId matchId, IndividualMatch individualMatch);
}
