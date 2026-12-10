package de.rwth.matchday.ranking.port.in;

import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.team.PlayerId;
import de.rwth.matchday.ranking.domain.model.rating.PlayerRating;
import de.rwth.matchday.ranking.domain.model.rating.TtrPoints;

public interface ManagePlayerRatingUseCase {
    PlayerRating initializeRating(PlayerId playerId, TtrPoints initialTtr, Integer kFactor);
    PlayerRating.RatingUpdate recordSinglesMatch(PlayerId playerId, MatchId matchId, TtrPoints opponentTtr, boolean won);
    PlayerRating getRating(PlayerId playerId);
}