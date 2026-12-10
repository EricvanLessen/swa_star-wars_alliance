package de.rwth.matchday.match.port.in;

import de.rwth.matchday.match.domain.model.match.*;

import java.util.List;

public interface UpdateMatchUseCase {
    // Application: Command
    public record UpdateMatchCommand(MatchId id, String opponentTeamName, Team team, String venue, String matchStatus, String matchResult, List<UpdateIndividualMatchUseCase.UpdateIndividualMatchCommand> matches) {
    }

    public Match update(UpdateMatchCommand updateMatchCommand);
}
