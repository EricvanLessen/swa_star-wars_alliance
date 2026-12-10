package de.rwth.matchday.ranking.domain;

import de.rwth.matchday.ranking.domain.model.exception.InvalidSetScoreException;
import de.rwth.matchday.ranking.domain.model.exception.UndecidedGameException;
import de.rwth.matchday.ranking.domain.model.ranking.GameOutcome;
import de.rwth.matchday.ranking.domain.service.GameOutcomeRules;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GameOutcomeRulesTest {

    @Test
    void sideWithMoreSetsWins() {
        assertThat(GameOutcomeRules.outcomeOf(List.of("11:8", "9:11", "11:7", "11:5"))).isEqualTo(GameOutcome.WON);
        assertThat(GameOutcomeRules.outcomeOf(List.of("8:11", "11:9", "5:11", "13:15"))).isEqualTo(GameOutcome.LOST);
    }

    @Test
    void gameWithoutWinnerIsRejected() {
        assertThatThrownBy(() -> GameOutcomeRules.outcomeOf(List.of("11:8", "8:11")))
                .isInstanceOf(UndecidedGameException.class);
        assertThatThrownBy(() -> GameOutcomeRules.outcomeOf(List.of()))
                .isInstanceOf(UndecidedGameException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"11:5", "11:5,11:7,5:11", "11:5,11:7,11:3,11:4", "11:5,11:7,11:3,5:11"})
    void gameNotPlayedOverThreeWinningSetsIsRejected(String setScores) {
        assertThatThrownBy(() -> GameOutcomeRules.outcomeOf(List.of(setScores.split(","))))
                .isInstanceOf(UndecidedGameException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"11-8", "elf:acht", "11:8:1", "", "11:10", "11:11", "12:12", "14:10", "-1:11"})
    void invalidSetScoreIsRejected(String setScore) {
        assertThatThrownBy(() -> GameOutcomeRules.outcomeOf(List.of("11:3", setScore, "11:4")))
                .isInstanceOf(InvalidSetScoreException.class);
    }
}
