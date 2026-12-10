package de.rwth.matchday.match.domain.model.match;
/**
import de.rwth.matchday.match.domain.model.exception.MatchIsCancelledException;
import de.rwth.matchday.match.domain.model.exception.MatchResultNotDecidedException;
import de.rwth.matchday.match.domain.model.individualmatch.IndividualMatch;
import de.rwth.matchday.match.domain.model.individualmatch.MatchType;
import de.rwth.matchday.match.domain.model.individualmatch.OpponentPlayer;
import de.rwth.matchday.match.domain.model.individualmatch.Player;
import de.rwth.matchday.match.domain.model.individualmatch.SetScore;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MatchTest {
    private static final List<SetScore> WON = List.of(SetScore.parse("11:5"), SetScore.parse("11:7"), SetScore.parse("11:9"));

    @Test
    void decidedResultCanBeConfirmed() {
        Match match = newMatch();
        match.addMatch(game(MatchType.DOUBLE));
        match.addMatch(game(MatchType.DOUBLE));
        for (int i = 0; i < 4; i++) {
            match.addMatch(game(MatchType.SINGLE));
        }

        assertEquals(MatchResult.OWN_WIN, match.confirmResult());
        assertEquals(MatchStatus.COMPLETED, match.getStatus());
    }

    @Test
    void openResultCannotBeConfirmed() {
        Match match = newMatch();
        match.addMatch(game(MatchType.DOUBLE));

        assertThrows(MatchResultNotDecidedException.class, match::confirmResult);
        assertThrows(MatchResultNotDecidedException.class, () -> newMatch().confirmResult());
    }

    @Test
    void walkoverCanBeConfirmedAndCancelledMatchCannot() {
        Match walkover = newMatch();
        walkover.triggerWalkover(MatchResult.OPPONENT_WIN);
        Match cancelled = newMatch();
        cancelled.cancelMatch();

        assertEquals(MatchResult.OPPONENT_WIN, walkover.confirmResult());
        assertThrows(MatchIsCancelledException.class, cancelled::confirmResult);
    }

    private static Match newMatch() {
        return new Match(LocalDate.of(2026, 9, 12), new OpponentTeam("TTC Gegner"), new Team(UUID.randomUUID()), MatchFormat.FOUR_PLAYER, Venue.HOME);
    }

    private static IndividualMatch game(MatchType type) {
        List<Player> own = type == MatchType.DOUBLE ? List.of(new Player(), new Player()) : List.of(new Player());
        List<OpponentPlayer> opponents = type == MatchType.DOUBLE ? List.of(new OpponentPlayer("Gegner A"), new OpponentPlayer("Gegner B")) : List.of(new OpponentPlayer("Gegner A"));
        return new IndividualMatch(type, own, opponents, WON);
    }
}
*/