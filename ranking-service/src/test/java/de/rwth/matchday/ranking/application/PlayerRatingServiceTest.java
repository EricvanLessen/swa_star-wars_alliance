package de.rwth.matchday.ranking.application;

import static org.junit.jupiter.api.Assertions.*;

import de.rwth.matchday.ranking.adapter.out.persistence.InMemoryPlayerRatingRepository;
import de.rwth.matchday.ranking.application.service.PlayerRatingService;
import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.rating.PlayerRating;
import de.rwth.matchday.ranking.domain.model.rating.TtrPoints;
import de.rwth.matchday.ranking.domain.model.team.PlayerId;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlayerRatingServiceTest {
    private PlayerRatingService service;

    @BeforeEach
    void setUp() {
        InMemoryPlayerRatingRepository repo = new InMemoryPlayerRatingRepository();
        service = new PlayerRatingService(repo, repo);
    }

    @Test
    void initializesWithDefaultKFactorAndPersistsMatches() {
        PlayerId playerId = new PlayerId(UUID.randomUUID());
        PlayerRating initialized = service.initializeRating(playerId, new TtrPoints(1500), null);

        assertEquals(16, initialized.kFactor());
        assertEquals(1500, initialized.currentTtr().value());

        MatchId match1 = new MatchId(UUID.randomUUID());
        PlayerRating.RatingUpdate update = service.recordSinglesMatch(playerId, match1, new TtrPoints(1500), true);

        assertEquals(8, update.delta());
        assertEquals(1508, update.newTtr().value());
        assertEquals(1508, service.getRating(playerId).currentTtr().value());
        assertEquals(1, service.getRating(playerId).matchesPlayed());
    }

    @Test
    void replayingSameMatchDoesNotDoubleCount() {
        PlayerId playerId = new PlayerId(UUID.randomUUID());
        MatchId matchId = new MatchId(UUID.randomUUID());
        service.initializeRating(playerId, new TtrPoints(1600), 16);

        service.recordSinglesMatch(playerId, matchId, new TtrPoints(1500), false);
        service.recordSinglesMatch(playerId, matchId, new TtrPoints(1500), false);

        PlayerRating current = service.getRating(playerId);
        assertEquals(1587, current.currentTtr().value());
        assertEquals(1, current.matchesPlayed());
    }

    @Test
    void throwsWhenPlayerNotInitialized() {
        PlayerId unknown = new PlayerId(UUID.randomUUID());

        assertThrows(IllegalArgumentException.class, () -> service.getRating(unknown));
        assertThrows(IllegalArgumentException.class,
            () -> service.recordSinglesMatch(unknown, new MatchId(UUID.randomUUID()), new TtrPoints(1500), true));
    }
}