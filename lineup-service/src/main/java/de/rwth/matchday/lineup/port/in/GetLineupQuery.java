package de.rwth.matchday.lineup.port.in;

import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.match.MatchId;

import java.util.List;

public interface GetLineupQuery {

    Lineup getLineup(LineupId lineupId);

    List<Lineup> getLineupsForMatch(MatchId matchId);
}
