package de.rwth.matchday.ranking.domain;

import static org.junit.jupiter.api.Assertions.*;

import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.rating.PlayerRating;
import de.rwth.matchday.ranking.domain.model.rating.TtrPoints;
import de.rwth.matchday.ranking.domain.model.team.PlayerId;
import de.rwth.matchday.ranking.domain.service.TtrCalculator;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PlayerRatingDomainTest {
    private final TtrCalculator calculator = new TtrCalculator();

    @Test
    void equalTtrGivesFiftyPercentAndEightPointSwing() {
        TtrPoints ttr = new TtrPoints(1500);

        assertEquals(0.5, calculator.winProbability(ttr, ttr), 1e-6);
        assertEquals(8, calculator.calculateDelta(ttr, ttr, true, TtrCalculator.DEFAULT_K_FACTOR));
        assertEquals(-8, calculator.calculateDelta(ttr, ttr, false, TtrCalculator.DEFAULT_K_FACTOR));
    }

    @Test
    void favoriteAndUnderdogDeltasSumToKFactor() {
        TtrPoints stronger = new TtrPoints(1600);
        TtrPoints weaker = new TtrPoints(1500);

        // 100-point favorite: +3 on win, -13 on loss (3 - 16 = -13)
        assertEquals(3, calculator.calculateDelta(stronger, weaker, true, 16));
        assertEquals(-13, calculator.calculateDelta(stronger, weaker, false, 16));

        // 100-point underdog: +13 on win, -3 on loss
        assertEquals(13, calculator.calculateDelta(weaker, stronger, true, 16));
        assertEquals(-3, calculator.calculateDelta(weaker, stronger, false, 16));
    }

    @Test
    void customKFactorScalesDelta() {
        TtrPoints ttr = new TtrPoints(1400);

        assertEquals(12, calculator.calculateDelta(ttr, ttr, true, 24));
        assertEquals(-12, calculator.calculateDelta(ttr, ttr, false, 24));
    }

    @Test
    void ratingNeverDropsBelowZero() {
        PlayerRating rating = PlayerRating.initialize(
            new PlayerId(UUID.randomUUID()), new TtrPoints(4), 16);

        PlayerRating.RatingUpdate update = rating.recordMatch(
            new MatchId(UUID.randomUUID()), new TtrPoints(4), false, calculator);

        assertEquals(-8, update.delta());
        assertEquals(0, update.newTtr().value());
        assertEquals(0, rating.currentTtr().value());
    }

    @Test
    void duplicateMatchIdWithSameDetailsIsIdempotent() {
        PlayerRating rating = PlayerRating.initialize(
            new PlayerId(UUID.randomUUID()), new TtrPoints(1500), 16);
        MatchId matchId = new MatchId(UUID.randomUUID());

        PlayerRating.RatingUpdate first = rating.recordMatch(matchId, new TtrPoints(1500), true, calculator);
        PlayerRating.RatingUpdate replay = rating.recordMatch(matchId, new TtrPoints(1500), true, calculator);

        assertEquals(first, replay);
        assertEquals(1508, rating.currentTtr().value());
        assertEquals(1, rating.matchesPlayed());
    }

    @Test
    void duplicateMatchIdWithDifferentDetailsIsRejected() {
        PlayerRating rating = PlayerRating.initialize(
            new PlayerId(UUID.randomUUID()), new TtrPoints(1500), 16);
        MatchId matchId = new MatchId(UUID.randomUUID());

        rating.recordMatch(matchId, new TtrPoints(1500), true, calculator);

        assertThrows(IllegalArgumentException.class,
            () -> rating.recordMatch(matchId, new TtrPoints(1500), false, calculator));
        assertEquals(1508, rating.currentTtr().value());
        assertEquals(1, rating.matchesPlayed());
    }

    @Test
    void rejectsInvalidDomainValues() {
        assertThrows(IllegalArgumentException.class, () -> new TtrPoints(-1));
        assertThrows(NullPointerException.class, () -> new PlayerId((UUID) null));
        assertThrows(IllegalArgumentException.class,
            () -> PlayerRating.initialize(new PlayerId(UUID.randomUUID()), new TtrPoints(1500), 0));
    }
}