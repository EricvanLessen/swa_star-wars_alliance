package de.rwth.matchday.ranking;

import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.ranking.GameOutcome;
import de.rwth.matchday.ranking.domain.model.ranking.GameType;
import de.rwth.matchday.ranking.domain.model.ranking.PlayedGame;
import de.rwth.matchday.ranking.domain.model.team.PlayerId;
import de.rwth.matchday.ranking.domain.model.team.TeamId;

import java.util.List;

public final class TestData {
    public static final TeamId TEAM = new TeamId("11111111-1111-1111-1111-000000000001");

    private TestData() {
    }

    /**
     * ids sort like their number, so the player id tie-break is predictable
     */
    public static PlayerId player(int number) {
        return new PlayerId(String.format("22222222-2222-2222-0001-%012d", number));
    }

    public static PlayedGame single(int player, GameOutcome outcome) {
        return new PlayedGame(GameType.SINGLE, List.of(player(player)), outcome);
    }

    public static PlayedGame doubles(int first, int second, GameOutcome outcome) {
        return new PlayedGame(GameType.DOUBLE, List.of(player(first), player(second)), outcome);
    }

    public static MatchId match(int number) {
        return new MatchId(String.format("33333333-3333-3333-3333-%012d", number));
    }
}
