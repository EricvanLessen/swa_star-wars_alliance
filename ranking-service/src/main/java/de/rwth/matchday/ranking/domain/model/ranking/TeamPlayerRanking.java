package de.rwth.matchday.ranking.domain.model.ranking;

import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.team.PlayerId;
import de.rwth.matchday.ranking.domain.model.team.TeamId;
import lombok.Getter;

import java.time.Instant;
import java.util.*;

/**
 * Aggregate Root - the internal player ranking ("Bilanz") of one team.
 * The counted games are kept per match as snapshots and the ranking is always recomputed from them:
 * a corrected result for the same match replaces the old games (no drift), recording an identical result again
 * changes nothing. Advisory only - this is not the official Mannschaftsmeldung (WO E 4.1, Q-TTR).
 */
public class TeamPlayerRanking {

    /**
     * singles balance desc, singles wins desc, doubles balance desc, player id asc (deterministic, no shared ranks)
     */
    private static final Comparator<Placement> RANKING_ORDER =
            Comparator.comparingInt((Placement placement) -> placement.balance().singlesBalance()).reversed()
                    .thenComparing(Comparator.comparingInt((Placement placement) -> placement.balance().singlesWins()).reversed())
                    .thenComparing(Comparator.comparingInt((Placement placement) -> placement.balance().doublesBalance()).reversed())
                    .thenComparing(placement -> placement.playerId().toString());

    @Getter
    private final TeamId teamId;
    private final LinkedHashMap<MatchId, List<PlayedGame>> gamesByMatch;
    private Map<PlayerId, Integer> previousRanks;
    @Getter
    private Instant updatedAt;

    /**
     * full constructor - used to reconstitute a ranking (e.g. by a persistence adapter)
     */
    public TeamPlayerRanking(TeamId teamId, Map<MatchId, List<PlayedGame>> gamesByMatch,
                             Map<PlayerId, Integer> previousRanks, Instant updatedAt) {
        this.teamId = Objects.requireNonNull(teamId, "teamId must not be null");
        this.gamesByMatch = new LinkedHashMap<>();
        gamesByMatch.forEach((matchId, games) -> this.gamesByMatch.put(matchId, List.copyOf(games)));
        this.previousRanks = Map.copyOf(previousRanks);
        this.updatedAt = updatedAt;
    }

    /**
     * Factory - a team without any counted match has an empty ranking.
     */
    public static TeamPlayerRanking empty(TeamId teamId) {
        return new TeamPlayerRanking(teamId, Map.of(), Map.of(), null);
    }

    /**
     * Stores the games of a confirmed match; a match that was recorded before is replaced (correction).
     *
     * @return true if the ranking (ranks or balances) changed - only then a PlayerRankingUpdated has to be published
     */
    public boolean recordMatch(MatchId matchId, List<PlayedGame> games) {
        Objects.requireNonNull(matchId, "matchId must not be null");
        List<PlayedGame> snapshot = List.copyOf(games);
        if (snapshot.equals(gamesByMatch.get(matchId))) {
            return false;
        }
        List<Placement> before = placements();
        gamesByMatch.put(matchId, snapshot);
        List<Placement> after = placements();
        // e.g. the same games in another order: stored, but the ranking and its previous ranks stay as they are
        if (after.equals(before)) {
            return false;
        }
        Map<PlayerId, Integer> ranksBefore = new HashMap<>();
        for (int i = 0; i < before.size(); i++) {
            ranksBefore.put(before.get(i).playerId(), i + 1);
        }
        previousRanks = Map.copyOf(ranksBefore);
        updatedAt = Instant.now();
        return true;
    }

    /**
     * only players with at least one counted game
     */
    public List<RankedPlayer> getRanking() {
        List<Placement> placements = placements();
        List<RankedPlayer> ranking = new ArrayList<>();
        for (int i = 0; i < placements.size(); i++) {
            Placement placement = placements.get(i);
            ranking.add(new RankedPlayer(i + 1, previousRanks.get(placement.playerId()), placement.playerId(), placement.balance()));
        }
        return List.copyOf(ranking);
    }

    public int matchesCounted() {
        return gamesByMatch.size();
    }

    public Map<MatchId, List<PlayedGame>> getGamesByMatch() {
        return Collections.unmodifiableMap(gamesByMatch);
    }

    public Map<PlayerId, Integer> getPreviousRanks() {
        return previousRanks;
    }

    private List<Placement> placements() {
        Map<PlayerId, PlayerBalance> balances = new HashMap<>();
        for (List<PlayedGame> games : gamesByMatch.values()) {
            for (PlayedGame game : games) {
                for (PlayerId playerId : game.ownPlayers()) {
                    balances.compute(playerId, (id, balance) -> (balance == null ? PlayerBalance.NONE : balance).with(game.type(), game.outcome()));
                }
            }
        }
        return balances.entrySet().stream()
                .map(entry -> new Placement(entry.getKey(), entry.getValue()))
                .sorted(RANKING_ORDER)
                .toList();
    }

    private record Placement(PlayerId playerId, PlayerBalance balance) {
    }
}
