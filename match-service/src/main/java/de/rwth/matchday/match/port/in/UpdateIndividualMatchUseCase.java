package de.rwth.matchday.match.port.in;

import de.rwth.matchday.match.domain.model.individualmatch.*;
import de.rwth.matchday.match.domain.model.match.Match;
import de.rwth.matchday.match.domain.model.match.MatchId;

import java.util.List;

public interface UpdateIndividualMatchUseCase {
    public record UpdateIndividualMatchCommand(IndividualMatchId individualMatchId, Short slot, String type, List<Player> ownPlayers, List<OpponentPlayer> opponents, List<SetScore> scores){

    }
    public Match updateIndividualMatch(MatchId matchId, UpdateIndividualMatchCommand updateIndividualMatchCommand);
}
