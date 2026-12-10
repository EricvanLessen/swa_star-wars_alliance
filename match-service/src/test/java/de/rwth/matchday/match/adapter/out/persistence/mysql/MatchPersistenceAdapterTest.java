/**package de.rwth.matchday.match.adapter.out.persistence.mysql;

import de.rwth.matchday.match.domain.model.individualmatch.IndividualMatch;
import de.rwth.matchday.match.domain.model.individualmatch.MatchType;
import de.rwth.matchday.match.domain.model.individualmatch.OpponentPlayer;
import de.rwth.matchday.match.domain.model.individualmatch.Player;
import de.rwth.matchday.match.domain.model.individualmatch.SetScore;
import de.rwth.matchday.match.domain.model.match.Match;
import de.rwth.matchday.match.domain.model.match.MatchFormat;
import de.rwth.matchday.match.domain.model.match.OpponentTeam;
import de.rwth.matchday.match.domain.model.match.Team;
import de.rwth.matchday.match.domain.model.match.Venue;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class MatchPersistenceAdapterTest {
    @Autowired
    private MatchPersistenceAdapter adapter;

    @Test
    void individualMatchesAndTheirSetsAreLoadedInTheirOrder() {
        Match match = new Match(LocalDate.of(2026, 9, 12), new OpponentTeam("TTC Gegner"), new Team(UUID.randomUUID()), MatchFormat.FOUR_PLAYER, Venue.HOME);
        match.addMatch(game(MatchType.DOUBLE, "11:7", "9:11", "11:9", "11:5"));
        match.addMatch(game(MatchType.DOUBLE, "5:11", "11:8", "11:6", "11:4"));
        match.addMatch(game(MatchType.SINGLE, "8:11", "11:9", "7:11", "11:6", "12:10"));
        adapter.saveMatch(match);

        match.addMatch(game(MatchType.SINGLE, "4:11", "11:13", "9:11"));
        adapter.saveMatch(match);
        Match loaded = adapter.loadMatch(match.getId());

        assertEquals(match.getMatches().stream().map(IndividualMatch::getId).toList(), loaded.getMatches().stream().map(IndividualMatch::getId).toList());
        assertEquals(List.of(MatchType.DOUBLE, MatchType.DOUBLE, MatchType.SINGLE, MatchType.SINGLE), loaded.getMatches().stream().map(IndividualMatch::getType).toList());
        assertEquals(List.of("8:11", "11:9", "7:11", "11:6", "12:10"), loaded.getMatches().get(2).getSetScores().stream().map(SetScore::toString).toList());
        assertEquals(3, loaded.getWins());
        assertEquals(1, loaded.getLosses());
    }

    private static IndividualMatch game(MatchType type, String... sets) {
        List<Player> own = type == MatchType.DOUBLE ? List.of(new Player(), new Player()) : List.of(new Player());
        List<OpponentPlayer> opponents = type == MatchType.DOUBLE ? List.of(new OpponentPlayer("Gegner A"), new OpponentPlayer("Gegner B")) : List.of(new OpponentPlayer("Gegner A"));
        return new IndividualMatch(type, own, opponents, Arrays.stream(sets).map(SetScore::parse).toList());
    }
}*/
