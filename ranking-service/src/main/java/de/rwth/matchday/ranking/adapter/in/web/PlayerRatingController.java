package de.rwth.matchday.ranking.adapter.in.web;

import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.team.PlayerId;
import de.rwth.matchday.ranking.domain.model.rating.PlayerRating;
import de.rwth.matchday.ranking.domain.model.rating.TtrPoints;
import de.rwth.matchday.ranking.port.in.ManagePlayerRatingUseCase;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/rankings/players/{playerId}/ttr")
public class PlayerRatingController {
    private final ManagePlayerRatingUseCase useCase;

    public PlayerRatingController(ManagePlayerRatingUseCase useCase) {
        this.useCase = useCase;
    }

    public record InitRatingRequest(int initialTtr, Integer kFactor) {}
    public record SinglesMatchRequest(int opponentTtr, boolean won) {}

    public record PlayerRatingResponse(UUID playerId, int currentTtr, int kFactor, int matchesPlayed) {
        static PlayerRatingResponse from(PlayerRating r) {
            return new PlayerRatingResponse(
                r.playerId().playerId(), r.currentTtr().value(), r.kFactor(), r.matchesPlayed());
        }
    }

    public record RatingUpdateResponse(UUID matchId, UUID playerId, int opponentTtr, boolean won,
                                       int previousTtr, int newTtr, int delta,
                                       double winProbability, int matchesPlayed) {
        static RatingUpdateResponse from(PlayerRating.RatingUpdate u) {
            return new RatingUpdateResponse(
                u.matchId().matchId(), u.playerId().playerId(), u.opponentTtr().value(), u.won(),
                u.previousTtr().value(), u.newTtr().value(), u.delta(),
                u.winProbability(), u.matchesPlayed());
        }
    }

    @PutMapping
    public PlayerRatingResponse initialize(@PathVariable UUID playerId, @RequestBody InitRatingRequest req) {
        if (req == null) throw new IllegalArgumentException("Request body is required");
        return PlayerRatingResponse.from(
            useCase.initializeRating(new PlayerId(playerId), new TtrPoints(req.initialTtr()), req.kFactor())
        );
    }

    @PutMapping("/matches/{matchId}")
    public RatingUpdateResponse recordMatch(@PathVariable UUID playerId,
                                            @PathVariable UUID matchId,
                                            @RequestBody SinglesMatchRequest req) {
        if (req == null) throw new IllegalArgumentException("Request body is required");
        return RatingUpdateResponse.from(
            useCase.recordSinglesMatch(
                new PlayerId(playerId), new MatchId(matchId), new TtrPoints(req.opponentTtr()), req.won())
        );
    }

    @GetMapping
    public PlayerRatingResponse get(@PathVariable UUID playerId) {
        return PlayerRatingResponse.from(useCase.getRating(new PlayerId(playerId)));
    }
}