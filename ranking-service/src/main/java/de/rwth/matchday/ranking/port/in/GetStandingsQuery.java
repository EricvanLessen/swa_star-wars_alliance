package de.rwth.matchday.ranking.port.in;

import de.rwth.matchday.ranking.domain.model.standing.Standing;

import java.util.List;

public interface GetStandingsQuery {

    /**
     * @return club-team standings of the season, empty if no result was recorded
     */
    List<Standing> getStandings(String season);
}
