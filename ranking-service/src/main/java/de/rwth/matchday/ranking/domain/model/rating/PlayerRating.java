package de.rwth.matchday.ranking.domain.model.rating;

import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.team.PlayerId;
import de.rwth.matchday.ranking.domain.service.TtrCalculator;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class PlayerRating {
    private final PlayerId playerId;
    private TtrPoints currentTtr;
    private final int kFactor;
    private final Map<MatchId, RatingUpdate> appliedMatches;

    public PlayerRating(PlayerId playerId, TtrPoints currentTtr, int kFactor,
                        Map<MatchId, RatingUpdate> appliedMatches) {
        if (playerId == null || currentTtr == null)
            throw new IllegalArgumentException("playerId and currentTtr are required");
        if (kFactor <= 0)
            throw new IllegalArgumentException("kFactor must be positive");
        this.playerId = playerId;
        this.currentTtr = currentTtr;
        this.kFactor = kFactor;
        this.appliedMatches = (appliedMatches == null)
            ? new LinkedHashMap<>()
            : new LinkedHashMap<>(appliedMatches);
    }

    public static PlayerRating initialize(PlayerId playerId, TtrPoints initialTtr, int kFactor) {
        return new PlayerRating(playerId, initialTtr, kFactor, Map.of());
    }

    public RatingUpdate recordMatch(MatchId matchId, TtrPoints opponentTtr, boolean won, TtrCalculator calculator) {
        if (matchId == null || opponentTtr == null)
            throw new IllegalArgumentException("matchId and opponentTtr are required");

        RatingUpdate existing = appliedMatches.get(matchId);
        if (existing != null) {
            if (existing.opponentTtr().equals(opponentTtr) && existing.won() == won) {
                return existing; // Idempotent duplicate: do not apply delta twice
            }
            throw new IllegalArgumentException(
                "Match " + matchId.toString() + " was already applied with different result details");
        }

        TtrPoints previous = this.currentTtr;
        double winProbability = calculator.winProbability(previous, opponentTtr);
        int delta = calculator.calculateDelta(previous, opponentTtr, won, this.kFactor);
        this.currentTtr = previous.applyDelta(delta);

        RatingUpdate update = new RatingUpdate(
            matchId, playerId, opponentTtr, won, previous, this.currentTtr,
            delta, winProbability, appliedMatches.size() + 1
        );
        appliedMatches.put(matchId, update);
        return update;
    }

    public PlayerId playerId() { return playerId; }
    public TtrPoints currentTtr() { return currentTtr; }
    public int kFactor() { return kFactor; }
    public int matchesPlayed() { return appliedMatches.size(); }
    public Map<MatchId, RatingUpdate> appliedMatches() {
        return Collections.unmodifiableMap(appliedMatches);
    }

    public record RatingUpdate(
        MatchId matchId,
        PlayerId playerId,
        TtrPoints opponentTtr,
        boolean won,
        TtrPoints previousTtr,
        TtrPoints newTtr,
        int delta,
        double winProbability,
        int matchesPlayed
    ) {}
}