package de.rwth.matchday.lineup.port.out;

import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.team.TeamId;

import java.util.List;

public interface LoadLineupPort {

    /**
     * @return the lineup or null if it does not exist
     */
    Lineup loadLineup(LineupId lineupId);

    List<Lineup> loadLineupsForMatch(MatchId matchId);

    List<Lineup> loadLineupsForTeam(TeamId teamId);
}
