package de.rwth.matchday.ranking.adapter.out.persistence;

import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.standing.ConfirmedResult;
import de.rwth.matchday.ranking.port.out.LoadResultsPort;
import de.rwth.matchday.ranking.port.out.SaveResultPort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * In-memory persistence (no database yet). One result per match id - a correction replaces the previous one.
 */
@Repository
@Profile("mockup")
public class ConfirmedResultRepositoryMockup implements LoadResultsPort, SaveResultPort {

    private final ConcurrentMap<MatchId, ConfirmedResult> results = new ConcurrentHashMap<>();

    @Override
    public List<ConfirmedResult> loadResultsForSeason(String season) {
        return results.values().stream()
                .filter(result -> result.season().equals(season))
                .toList();
    }

    @Override
    public void saveResult(ConfirmedResult result) {
        results.put(result.matchId(), result);
    }
}
