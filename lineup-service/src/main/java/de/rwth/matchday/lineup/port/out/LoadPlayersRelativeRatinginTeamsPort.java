package de.rwth.matchday.lineup.port.out;

import de.rwth.matchday.lineup.domain.model.ranking.PlayerRanking;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRankingEntry;
import de.rwth.matchday.lineup.domain.model.team.TeamId;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
//TODO give this interface a more fitting name
public interface LoadPlayersRelativeRatinginTeamsPort {

    //perhaps define a new record for this return
    public List<PlayerRanking> loadPlayerRankings(Collection<TeamId> teamIds);
}
