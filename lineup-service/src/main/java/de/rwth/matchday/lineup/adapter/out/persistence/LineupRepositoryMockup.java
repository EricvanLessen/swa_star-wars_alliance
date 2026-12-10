package de.rwth.matchday.lineup.adapter.out.persistence;

import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.port.out.LoadLineupPort;
import de.rwth.matchday.lineup.port.out.SaveLineupPort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * In-memory persistence (no database yet, Exercise 4/5).
 */
@Repository
@Profile("mockup")
public class LineupRepositoryMockup implements LoadLineupPort, SaveLineupPort {

    private final ConcurrentMap<LineupId, Lineup> lineups = new ConcurrentHashMap<>();

    @Override
    public Lineup loadLineup(LineupId lineupId) {
        return lineups.get(lineupId);
    }

    @Override
    public List<Lineup> loadLineupsForMatch(MatchId matchId) {
        return lineups.values().stream()
                .filter(lineup -> lineup.getMatchId().equals(matchId))
                .sorted(Comparator.comparing(Lineup::getProposedAt))
                .toList();
    }

    @Override
    public List<Lineup> loadLineupsForTeam(TeamId teamId) {
        return lineups.values().stream()
                .filter(lineup -> lineup.getTeamId().equals(teamId))
                .sorted(Comparator.comparing(Lineup::getProposedAt))
                .toList();
    }

    @Override
    public void saveLineup(Lineup lineup) {
        lineups.put(lineup.getId(), lineup);
    }
}
