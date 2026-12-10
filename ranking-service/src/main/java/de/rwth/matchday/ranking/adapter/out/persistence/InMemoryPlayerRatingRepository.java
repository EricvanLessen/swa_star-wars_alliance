package de.rwth.matchday.ranking.adapter.out.persistence;

import de.rwth.matchday.ranking.domain.model.team.PlayerId;
import de.rwth.matchday.ranking.domain.model.rating.PlayerRating;
import de.rwth.matchday.ranking.port.out.LoadPlayerRatingPort;
import de.rwth.matchday.ranking.port.out.SavePlayerRatingPort;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryPlayerRatingRepository implements LoadPlayerRatingPort, SavePlayerRatingPort {
    private final ConcurrentMap<PlayerId, PlayerRating> ratings = new ConcurrentHashMap<>();

    @Override
    public Optional<PlayerRating> findByPlayerId(PlayerId playerId) {
        return Optional.ofNullable(ratings.get(playerId));
    }

    @Override
    public void save(PlayerRating rating) {
        ratings.put(rating.playerId(), rating);
    }
}