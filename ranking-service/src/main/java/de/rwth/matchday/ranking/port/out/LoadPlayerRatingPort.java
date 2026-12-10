package de.rwth.matchday.ranking.port.out;

import de.rwth.matchday.ranking.domain.model.rating.PlayerRating;
import de.rwth.matchday.ranking.domain.model.team.PlayerId;

import java.util.Optional;

public interface LoadPlayerRatingPort {
    Optional<PlayerRating> findByPlayerId(PlayerId playerId);
}