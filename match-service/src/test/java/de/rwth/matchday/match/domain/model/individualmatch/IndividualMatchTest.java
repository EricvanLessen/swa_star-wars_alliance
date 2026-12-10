/**package de.rwth.matchday.match.domain.model.individualmatch;

import de.rwth.matchday.match.domain.model.exception.*;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


class IndividualMatchTest {

    private static List<SetScore> sets(String... scores) {
        return new ArrayList<>(Arrays.stream(scores).map(SetScore::parse).toList());
    }

    private static IndividualMatch single(List<SetScore> setScores) {
        return new IndividualMatch(MatchType.SINGLE, List.of(new Player()), List.of(new OpponentPlayer("Max Mustermann")), setScores);
    }

    @Test
    void gamesWonWithThreeSetsAreFinished() {
        assertTrue(single(sets("11:5", "11:7", "11:3")).didOurTeamWin());
        assertTrue(single(sets("11:5", "8:11", "11:7", "11:3")).didOurTeamWin());
        assertTrue(single(sets("11:5", "8:11", "11:7", "9:11", "12:10")).didOurTeamWin());
        assertFalse(single(sets("5:11", "11:8", "7:11", "11:9", "9:11")).didOurTeamWin());
    }

    @Test
    void gameWithOnlyTwoWinningSetsIsNotFinished() {
        assertThrows(MatchIsNotFinishedException.class, () -> single(sets("11:5", "8:11", "11:7")));
        assertThrows(MatchIsNotFinishedException.class, () -> single(sets("11:5", "8:11", "11:7", "9:11")));
        assertThrows(TooFewScoresException.class, () -> single(sets("11:5", "11:7")));
    }

    @Test
    void setsAfterTheThirdWinningSetAreRejected() {
        assertThrows(MatchIsAlreadyDecidedException.class, () -> single(sets("11:5", "11:7", "11:3", "8:11")));
        assertThrows(TooManyScoresException.class, () -> single(sets("11:5", "8:11", "11:7", "9:11", "11:3", "11:2")));
    }

    @Test
    void addScoreAcceptsSetsUntilTheGameIsDecided() {
        IndividualMatch game = new IndividualMatch(new IndividualMatchId(), MatchType.SINGLE, List.of(new Player()),
                List.of(new OpponentPlayer("Max Mustermann")), (short) 0, new ArrayList<>());

        for (SetScore set : sets("11:5", "8:11", "11:7")) {
            game.addScore(set);
            assertFalse(game.isValidFinishedMatch());
        }
        game.addScore(SetScore.parse("11:3"));

        assertTrue(game.isValidFinishedMatch());
        assertThrows(MatchIsAlreadyDecidedException.class, () -> game.addScore(SetScore.parse("11:1")));
    }

    @Test
    void playerListsAreCheckedAgainstTheGameType() {
        assertDoesNotThrow(() -> new IndividualMatch(MatchType.DOUBLE, List.of(new Player(), new Player()),
                List.of(new OpponentPlayer("Gast Eins"), new OpponentPlayer("Gast Zwei")), sets("11:5", "11:7", "11:3")));
        assertThrows(InvalidPlayerListSizeException.class, () -> new IndividualMatch(MatchType.SINGLE,
                List.of(new Player(), new Player()), List.of(new OpponentPlayer("Gast Eins")), sets("11:5", "11:7", "11:3")));
        Player player = new Player();
        assertThrows(DuplicatePlayerException.class, () -> new IndividualMatch(MatchType.DOUBLE, List.of(player, player),
                List.of(new OpponentPlayer("Gast Eins"), new OpponentPlayer("Gast Zwei")), sets("11:5", "11:7", "11:3")));
    }
}
*/