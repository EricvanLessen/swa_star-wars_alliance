package de.rwth.matchday.match.adapter.out.persistence.mysql;

import de.rwth.matchday.match.domain.model.match.*;

public class MatchMapper {

    static Match mapToDomainEntity(
            MatchJpaEntity match
    ) {
        return new Match(new MatchId(match.getId()),MatchStatus.valueOf(match.getStatus()),  new OpponentTeam(match.getOpponentTeam()), new Team(match.getTeam()),Venue.valueOf(match.getVenue()),match.getMatches().stream().map(IndividualMatchMapper::mapToDomainEntity).toList(),  MatchFormat.valueOf(match.getMatchFormat()),  MatchResult.valueOf(match.getMatchResult()));
    }
    static MatchJpaEntity mapToJpaEntity(Match match) {
        return new MatchJpaEntity( match.getId().matchId(), match.getStatus().name(), match.getOpponentTeam().name(), match.getTeam().teamId(),match.getVenue().name(),match.getMatches().stream().map(IndividualMatchMapper::mapToJpaEntity).toList(),match.getMatchFormat().name(), match.didOurTeamWin().name());
    }
}
