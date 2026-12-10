package de.rwth.matchday.ranking.application;

import de.rwth.matchday.ranking.adapter.out.persistence.ConfirmedResultRepositoryMockup;
import de.rwth.matchday.ranking.adapter.out.persistence.PlayerRankingRepositoryMockup;
import de.rwth.matchday.ranking.application.service.PlayerRankingService;
import de.rwth.matchday.ranking.domain.exception.BusinessRuleViolation;
import de.rwth.matchday.ranking.domain.model.exception.InvalidSeasonException;
import de.rwth.matchday.ranking.domain.model.ranking.GameType;
import de.rwth.matchday.ranking.domain.model.ranking.PlayerRankingUpdated;
import de.rwth.matchday.ranking.domain.model.ranking.RankedPlayer;
import de.rwth.matchday.ranking.domain.model.standing.MatchOutcome;
import de.rwth.matchday.ranking.port.in.RecordMatchResultUseCase.GameResult;
import de.rwth.matchday.ranking.port.in.RecordMatchResultUseCase.RecordMatchResultCommand;
import de.rwth.matchday.ranking.port.out.PublishRankingEventPort;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static de.rwth.matchday.ranking.TestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PlayerRankingServiceTest {
    private final PlayerRankingRepositoryMockup rankingRepository = new PlayerRankingRepositoryMockup();
    private final ConfirmedResultRepositoryMockup resultRepository = new ConfirmedResultRepositoryMockup();
    private final PublishRankingEventPort publishRankingEventPort = mock(PublishRankingEventPort.class);
    private final PlayerRankingService service =
            new PlayerRankingService(rankingRepository, rankingRepository, resultRepository, publishRankingEventPort);

    private static GameResult single(int slot, int player, String... setScores) {
        return new GameResult(slot, GameType.SINGLE, List.of(player(player)), List.of(setScores));
    }

    private static RecordMatchResultCommand result(int match, String season, MatchOutcome outcome, GameResult... games) {
        return new RecordMatchResultCommand(match(match), TEAM, season, outcome, List.of(games));
    }

    @Test
    void publishesPlayerRankingUpdatedOnlyWhenTheRankingChanged() {
        var first = result(1, null, null, single(1, 1, "11:3", "11:4", "11:5"), single(2, 2, "3:11", "4:11", "5:11"));
        service.recordMatchResult(first);
        service.recordMatchResult(first);
        verify(publishRankingEventPort, times(1)).publishPlayerRankingUpdated(any());

        // correction of the same match: player 2 won, player 1 lost
        service.recordMatchResult(result(1, null, null, single(1, 1, "3:11", "4:11", "5:11"), single(2, 2, "11:3", "11:4", "11:5")));

        ArgumentCaptor<PlayerRankingUpdated> event = ArgumentCaptor.forClass(PlayerRankingUpdated.class);
        verify(publishRankingEventPort, times(2)).publishPlayerRankingUpdated(event.capture());
        PlayerRankingUpdated correction = event.getAllValues().get(1);
        assertThat(correction.teamId()).isEqualTo(TEAM);
        assertThat(correction.matchId()).isEqualTo(match(1));
        assertThat(correction.updatedAt()).isNotNull();
        assertThat(correction.ranking()).extracting(RankedPlayer::playerId).containsExactly(player(2), player(1));
        assertThat(correction.ranking()).extracting(RankedPlayer::previousRank).containsExactly(2, 1);
        assertThat(service.getPlayerRanking(TEAM).matchesCounted()).isEqualTo(1);
    }

    @Test
    void recordsTheTeamStandingIfSeasonAndResultAreGiven() {
        service.recordMatchResult(result(1, "2026/27", MatchOutcome.OWN_WIN, single(1, 1, "11:3", "11:4", "11:5")));
        service.recordMatchResult(result(2, "2026/27", null, single(1, 1, "11:3", "11:4", "11:5")));

        assertThat(resultRepository.loadResultsForSeason("2026/27")).singleElement()
                .satisfies(result -> assertThat(result.matchId()).isEqualTo(match(1)));
    }

    @Test
    void invalidResultIsRejectedAsAWhole() {
        assertThatThrownBy(() -> service.recordMatchResult(
                result(1, null, null, single(1, 1, "11:3", "11:4", "11:5"), single(2, 2, "11:3", "11:11", "11:5"))))
                .isInstanceOf(BusinessRuleViolation.class);
        assertThatThrownBy(() -> service.recordMatchResult(
                result(2, null, MatchOutcome.OWN_WIN, single(1, 1, "11:3", "11:4", "11:5"))))
                .isInstanceOf(InvalidSeasonException.class);

        assertThat(service.getPlayerRanking(TEAM).getRanking()).isEmpty();
        assertThat(service.getPlayerRanking(TEAM).matchesCounted()).isZero();
        verifyNoInteractions(publishRankingEventPort);
    }
}
