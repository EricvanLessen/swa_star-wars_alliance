package de.rwth.matchday.match.adapter.out.persistence.mongodb;

import de.rwth.matchday.match.domain.model.match.*;

public class MatchMapper {
    static Match mapToDomainEntity(
            MatchDocument match
    ) {
        return new Match(new MatchId(match.id()), MatchStatus.valueOf(match.status()),  new OpponentTeam(match.opponentTeam()), new Team(match.team()),Venue.valueOf(match.venue()),match.matches().stream().map(de.rwth.matchday.match.adapter.out.persistence.mongodb.IndividualMatchMapper::mapToIndividualMatch).toList(),  MatchFormat.valueOf(match.matchFormat()),  MatchResult.valueOf(match.matchResult()));
    }
    static MatchDocument mapToDocumentEntity(Match match) {
        return new MatchDocument( match.getId().matchId(), match.getStatus().name(), match.getOpponentTeam().name(),match.getTeam().teamId(),match.getVenue().name(),match.getMatches().stream().map(de.rwth.matchday.match.adapter.out.persistence.mongodb.IndividualMatchMapper::mapToDocumentEntity).toList(),match.getMatchFormat().name(), match.didOurTeamWin().name());
    }
}
