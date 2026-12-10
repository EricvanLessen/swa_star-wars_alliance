package de.rwth.matchday.match.port.in;

import de.rwth.matchday.match.domain.model.individualmatch.IndividualMatchId;
import de.rwth.matchday.match.domain.model.individualmatch.OpponentPlayer;
import de.rwth.matchday.match.domain.model.individualmatch.Player;
import de.rwth.matchday.match.domain.model.individualmatch.SetScore;
import de.rwth.matchday.match.domain.model.match.Match;
import de.rwth.matchday.match.domain.model.match.MatchId;
import de.rwth.matchday.match.domain.model.match.Team;

import java.util.List;
import java.util.UUID;

public interface FinalizeMatchUseCase {
    // Application: Command
    public record FinalizeMatchCommand(UUID id, String opponentTeamName, UUID team, String venue, String matchStatus, String matchResult, String matchFormat, List<FinalizeIndividualMatchCommand> matches) {
    }
    public record FinalizeIndividualMatchCommand(UUID individualMatchId, Short slot, String type, List<UUID> ownPlayers, List<String> opponents, List<SetScore> scores){

    }
    public Match finalizeMatch(FinalizeMatchCommand match);
}
