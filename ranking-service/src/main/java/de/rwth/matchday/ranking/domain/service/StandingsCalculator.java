package de.rwth.matchday.ranking.domain.service;

import de.rwth.matchday.ranking.domain.model.standing.ConfirmedResult;
import de.rwth.matchday.ranking.domain.model.standing.Standing;
import de.rwth.matchday.ranking.domain.model.team.TeamId;

import java.util.*;

/**
 * Domain Service - provisional points policy (win = 2, draw = 1, loss = 0) and deterministic club-team standings.
 * No official tie-breaks (game or set difference, direct comparison) are claimed: equal points share a rank,
 * the display order within a tie is by team id. Stateless, therefore static.
 */
public final class StandingsCalculator {
    public static final String SCORING_RULE = "DEMO_WIN_2_DRAW_1_LOSS_0";

    private StandingsCalculator() {
    }

    public static List<Standing> calculate(Collection<ConfirmedResult> results) {
        Map<TeamId, Totals> totals = new HashMap<>();
        for (ConfirmedResult result : results) {
            Totals t = totals.computeIfAbsent(result.teamId(), ignored -> new Totals());
            switch (result.outcome()) {
                case OWN_WIN -> t.wins++;
                case OPPONENT_WIN -> t.losses++;
                case DRAW -> t.draws++;
                case PENDING -> throw new IllegalStateException("a pending result cannot be ranked");
            }
        }

        List<Map.Entry<TeamId, Totals>> sorted = new ArrayList<>(totals.entrySet());
        sorted.sort(Comparator.<Map.Entry<TeamId, Totals>>comparingInt(e -> e.getValue().points())
                .reversed().thenComparing(e -> e.getKey().toString()));

        List<Standing> standings = new ArrayList<>();
        int previousPoints = Integer.MIN_VALUE;
        int rank = 0;
        for (int i = 0; i < sorted.size(); i++) {
            var entry = sorted.get(i);
            Totals t = entry.getValue();
            if (t.points() != previousPoints) {
                rank = i + 1;
            }
            standings.add(new Standing(entry.getKey(), t.wins + t.draws + t.losses, t.wins, t.draws, t.losses, t.points(), rank));
            previousPoints = t.points();
        }
        return List.copyOf(standings);
    }

    private static final class Totals {
        int wins;
        int draws;
        int losses;

        int points() {
            return wins * 2 + draws;
        }
    }
}
