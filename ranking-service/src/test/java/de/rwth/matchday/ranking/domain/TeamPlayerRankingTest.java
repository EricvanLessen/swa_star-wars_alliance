package de.rwth.matchday.ranking.domain;

import de.rwth.matchday.ranking.domain.model.exception.InvalidGamePlayersException;
import de.rwth.matchday.ranking.domain.model.ranking.*;
import de.rwth.matchday.ranking.domain.model.team.PlayerId;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static de.rwth.matchday.ranking.TestData.*;
import static de.rwth.matchday.ranking.domain.model.ranking.GameOutcome.LOST;
import static de.rwth.matchday.ranking.domain.model.ranking.GameOutcome.WON;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TeamPlayerRankingTest {
    private final TeamPlayerRanking ranking = TeamPlayerRanking.empty(TEAM);

    private List<PlayerId> order() {
        return ranking.getRanking().stream().map(RankedPlayer::playerId).toList();
    }

    private static List<PlayerId> players(int... numbers) {
        return Arrays.stream(numbers).mapToObj(n -> player(n)).toList();
    }

    @Test
    void ordersBySinglesBalanceThenSinglesWinsThenDoublesBalanceThenPlayerId() {
        ranking.recordMatch(match(1), List.of(single(7, LOST), doubles(6, 5, WON), single(4, LOST), single(3, WON),
                single(2, WON), single(1, WON), doubles(3, 1, WON), doubles(4, 7, LOST)));
        ranking.recordMatch(match(2), List.of(single(1, WON), single(1, LOST), single(3, LOST), single(4, WON), single(7, LOST)));

        // 1: +1 (2 wins), 2: +1 (1 win), 3/4: 0 (1 win) doubles +1/-1, 5/6: 0 (0 wins) doubles +1, 7: -2
        assertThat(order()).containsExactlyElementsOf(players(1, 2, 3, 4, 5, 6, 7));
        assertThat(ranking.getRanking()).extracting(RankedPlayer::rank).containsExactly(1, 2, 3, 4, 5, 6, 7);
        assertThat(ranking.getRanking().get(0).balance()).isEqualTo(new PlayerBalance(2, 1, 1, 0));
        assertThat(ranking.getRanking().get(6).balance().singlesBalance()).isEqualTo(-2);
        assertThat(ranking.matchesCounted()).isEqualTo(2);
    }

    @Test
    void correctedResultOfTheSameMatchReplacesItsGames() {
        ranking.recordMatch(match(1), List.of(single(1, WON), single(2, LOST)));

        boolean changed = ranking.recordMatch(match(1), List.of(single(1, LOST), single(2, WON)));

        assertThat(changed).isTrue();
        assertThat(ranking.matchesCounted()).isEqualTo(1);
        assertThat(order()).containsExactlyElementsOf(players(2, 1));
        assertThat(ranking.getRanking().get(1).balance()).isEqualTo(new PlayerBalance(0, 1, 0, 0));
    }

    @Test
    void identicalResultTwiceChangesNothing() {
        assertThat(ranking.recordMatch(match(1), List.of(single(1, WON), doubles(1, 2, LOST)))).isTrue();
        List<RankedPlayer> before = ranking.getRanking();
        var updatedAt = ranking.getUpdatedAt();

        assertThat(ranking.recordMatch(match(1), List.of(single(1, WON), doubles(1, 2, LOST)))).isFalse();
        // same games in another order do not change the ranking either
        assertThat(ranking.recordMatch(match(1), List.of(doubles(1, 2, LOST), single(1, WON)))).isFalse();

        assertThat(ranking.getRanking()).isEqualTo(before);
        assertThat(ranking.getUpdatedAt()).isEqualTo(updatedAt);
        assertThat(ranking.matchesCounted()).isEqualTo(1);
    }

    @Test
    void previousRankIsTheRankBeforeTheLatestChange() {
        ranking.recordMatch(match(1), List.of(single(1, WON), single(2, LOST)));
        assertThat(ranking.getRanking()).extracting(RankedPlayer::previousRank).containsExactly(null, null);

        ranking.recordMatch(match(2), List.of(single(2, WON), single(2, WON), single(1, LOST)));
        assertThat(order()).containsExactlyElementsOf(players(2, 1));
        assertThat(ranking.getRanking()).extracting(RankedPlayer::previousRank).containsExactly(2, 1);

        ranking.recordMatch(match(3), List.of(single(3, WON)));
        assertThat(order()).containsExactlyElementsOf(players(2, 3, 1));
        assertThat(ranking.getRanking()).extracting(RankedPlayer::previousRank).containsExactly(1, null, 2);

        // a duplicate keeps the previous ranks of the latest real change
        ranking.recordMatch(match(3), List.of(single(3, WON)));
        assertThat(ranking.getRanking()).extracting(RankedPlayer::previousRank).containsExactly(1, null, 2);
    }

    @Test
    void singleNeedsOneAndDoubleTwoDifferentPlayers() {
        assertThatThrownBy(() -> new PlayedGame(GameType.SINGLE, players(1, 2), WON))
                .isInstanceOf(InvalidGamePlayersException.class);
        assertThatThrownBy(() -> new PlayedGame(GameType.DOUBLE, players(1), WON))
                .isInstanceOf(InvalidGamePlayersException.class);
        assertThatThrownBy(() -> new PlayedGame(GameType.DOUBLE, players(1, 1), WON))
                .isInstanceOf(InvalidGamePlayersException.class);
    }
}
