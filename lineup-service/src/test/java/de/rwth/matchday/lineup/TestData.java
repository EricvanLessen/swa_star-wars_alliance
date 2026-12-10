package de.rwth.matchday.lineup;

import de.rwth.matchday.lineup.domain.model.lineup.DoublesPair;
import de.rwth.matchday.lineup.domain.model.lineup.LineupComposition;
import de.rwth.matchday.lineup.domain.model.team.MatchFormat;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.Squad;
import de.rwth.matchday.lineup.domain.model.team.TeamId;

import java.util.List;
import java.util.stream.IntStream;

public final class TestData {
    public static final TeamId TEAM = new TeamId();
    // squad order = Mannschaftsmeldung, P.get(0) is position 1
    public static final List<PlayerId> P = IntStream.range(0, 8).mapToObj(i -> new PlayerId()).toList();
    public static final Squad SIX_PLAYER_SQUAD = new Squad(TEAM, MatchFormat.SIX_PLAYER, P);

    private TestData() {
    }

    public static DoublesPair pair(int positionA, int positionB) {
        return new DoublesPair(P.get(positionA - 1), P.get(positionB - 1));
    }

    /**
     * players 1-6, doubles 1+2, 3+4, 5+6 (Platzziffer 3, 7, 11)
     */
    public static LineupComposition validSixPlayerComposition() {
        return new LineupComposition(P.subList(0, 6), List.of(pair(1, 2), pair(3, 4), pair(5, 6)));
    }
}
