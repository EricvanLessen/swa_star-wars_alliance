package de.rwth.matchday.ranking.application.service;

import de.rwth.matchday.ranking.domain.model.exception.InvalidSeasonException;
import de.rwth.matchday.ranking.domain.model.standing.ConfirmedResult;
import de.rwth.matchday.ranking.domain.model.standing.Standing;
import de.rwth.matchday.ranking.domain.service.StandingsCalculator;
import de.rwth.matchday.ranking.port.in.GetStandingsQuery;
import de.rwth.matchday.ranking.port.in.RecordConfirmedResultUseCase;
import de.rwth.matchday.ranking.port.out.LoadResultsPort;
import de.rwth.matchday.ranking.port.out.SaveResultPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Application Service - club-team standings per season; the points policy lives in the domain (StandingsCalculator).
 */
@Service
@RequiredArgsConstructor
public class StandingsService implements RecordConfirmedResultUseCase, GetStandingsQuery {
    private final LoadResultsPort loadResultsPort;
    private final SaveResultPort saveResultPort;

    @Override
    public ConfirmedResult recordResult(RecordConfirmedResultCommand command) {
        ConfirmedResult result = new ConfirmedResult(command.matchId(), command.season(), command.teamId(), command.result());
        saveResultPort.saveResult(result);
        return result;
    }

    @Override
    public List<Standing> getStandings(String season) {
        if (season == null || season.isBlank()) {
            throw new InvalidSeasonException();
        }
        return StandingsCalculator.calculate(loadResultsPort.loadResultsForSeason(season.strip()));
    }
}
