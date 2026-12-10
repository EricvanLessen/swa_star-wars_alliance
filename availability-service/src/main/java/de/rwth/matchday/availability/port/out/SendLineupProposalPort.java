package de.rwth.matchday.availability.port.out;

import de.rwth.matchday.availability.domain.MatchId;
import de.rwth.matchday.availability.domain.PlayerId;
import de.rwth.matchday.availability.domain.TeamId;
import java.util.List;

public interface SendLineupProposalPort {
    void sendProposal(MatchId matchId, TeamId teamId, List<PlayerId> availablePlayers);
}