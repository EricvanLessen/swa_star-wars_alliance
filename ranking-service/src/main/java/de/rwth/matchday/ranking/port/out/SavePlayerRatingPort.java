package de.rwth.matchday.ranking.port.out;

import de.rwth.matchday.ranking.domain.model.rating.PlayerRating;

public interface SavePlayerRatingPort {
    void save(PlayerRating rating);
}