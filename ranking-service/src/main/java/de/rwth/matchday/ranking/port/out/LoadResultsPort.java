package de.rwth.matchday.ranking.port.out;

import de.rwth.matchday.ranking.domain.model.standing.ConfirmedResult;

import java.util.List;

public interface LoadResultsPort {

    List<ConfirmedResult> loadResultsForSeason(String season);
}
