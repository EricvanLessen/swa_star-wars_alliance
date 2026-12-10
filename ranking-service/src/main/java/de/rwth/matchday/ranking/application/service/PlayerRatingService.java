package de.rwth.matchday.ranking.application.service;

import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.rating.PlayerRating;
import de.rwth.matchday.ranking.domain.model.rating.TtrPoints;
import de.rwth.matchday.ranking.domain.model.team.PlayerId;
import de.rwth.matchday.ranking.domain.service.TtrCalculator;
import de.rwth.matchday.ranking.port.in.ManagePlayerRatingUseCase;
import de.rwth.matchday.ranking.port.out.LoadPlayerRatingPort;
import de.rwth.matchday.ranking.port.out.SavePlayerRatingPort;
import org.springframework.stereotype.Service;

@Service
public class PlayerRatingService implements ManagePlayerRatingUseCase {
    private final LoadPlayerRatingPort loadRating;
    private final SavePlayerRatingPort saveRating;
    private final TtrCalculator calculator = new TtrCalculator();

    public PlayerRatingService(LoadPlayerRatingPort loadRating, SavePlayerRatingPort saveRating) {
        this.loadRating = loadRating;
        this.saveRating = saveRating;
    }

    @Override
    public PlayerRating initializeRating(PlayerId playerId, TtrPoints initialTtr, Integer kFactor) {
        int k = (kFactor != null) ? kFactor : TtrCalculator.DEFAULT_K_FACTOR;
        PlayerRating rating = PlayerRating.initialize(playerId, initialTtr, k);
        saveRating.save(rating);
        return rating;
    }

    @Override
    public PlayerRating.RatingUpdate recordSinglesMatch(PlayerId playerId, MatchId matchId,
                                                        TtrPoints opponentTtr, boolean won) {
        PlayerRating rating = getRating(playerId);
        PlayerRating.RatingUpdate update = rating.recordMatch(matchId, opponentTtr, won, calculator);
        saveRating.save(rating);
        return update;
    }

    @Override
    public PlayerRating getRating(PlayerId playerId) {
        return loadRating.findByPlayerId(playerId)
            .orElseThrow(() -> new IllegalArgumentException(
                "No TTR rating initialized for player: " + playerId.playerId()));
    }
}