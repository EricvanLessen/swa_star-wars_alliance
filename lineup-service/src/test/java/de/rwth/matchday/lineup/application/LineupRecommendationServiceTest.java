package de.rwth.matchday.lineup.application;

import de.rwth.matchday.lineup.adapter.out.persistence.LineupRepositoryMockup;
import de.rwth.matchday.lineup.adapter.out.persistence.RecommendationRepositoryMockup;
import de.rwth.matchday.lineup.application.exception.ExternalServiceUnavailableException;
import de.rwth.matchday.lineup.application.service.LineupRecommendationService;
import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.lineup.RejectionReason;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRanking;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRankingEntry;
import de.rwth.matchday.lineup.domain.model.recommendation.*;
import de.rwth.matchday.lineup.domain.model.team.MatchFormat;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.Squad;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.port.in.CheckLineupUseCase.CheckLineupCommand;
import de.rwth.matchday.lineup.port.in.CheckLineupsAfterRankingUpdateUseCase.RankingUpdatedCommand;
import de.rwth.matchday.lineup.port.in.RequestLineupRecommendationUseCase.RequestLineupRecommendationCommand;
import de.rwth.matchday.lineup.port.out.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static de.rwth.matchday.lineup.TestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LineupRecommendationServiceTest {
    private final LoadSquadPort loadSquadPort = mock(LoadSquadPort.class);
    private final LoadAvailabilityPort loadAvailabilityPort = mock(LoadAvailabilityPort.class);
    private final LoadPlayerNamesPort loadPlayerNamesPort = mock(LoadPlayerNamesPort.class);
    private final LoadPlayerRankingPort loadPlayerRankingPort = mock(LoadPlayerRankingPort.class);
    private final LineupAdvisorPort advisor = mock(LineupAdvisorPort.class);
    private final PublishLineupEventPort publishLineupEventPort = mock(PublishLineupEventPort.class);
    private final LineupRepositoryMockup lineups = new LineupRepositoryMockup();
    private final RecommendationRepositoryMockup repository = new RecommendationRepositoryMockup();
    private LineupRecommendationService service;

    @BeforeEach
    void setUp() {
        when(loadSquadPort.loadSquad(TEAM)).thenReturn(SIX_PLAYER_SQUAD);
        when(loadAvailabilityPort.loadAvailability(any())).thenReturn(Availability.unknown());
        when(loadPlayerNamesPort.loadPlayerNames(any())).thenReturn(Map.of(P.get(0), "Anton Albers"));
        when(loadPlayerRankingPort.loadPlayerRanking(TEAM)).thenReturn(PlayerRanking.empty(TEAM));
        service = new LineupRecommendationService(loadSquadPort, loadAvailabilityPort, loadPlayerNamesPort, loadPlayerRankingPort,
                lineups, advisor, repository, repository, publishLineupEventPort, recommendationId -> { }, Duration.ZERO);
    }

    private LineupRecommendation request() {
        return service.request(new RequestLineupRecommendationCommand(new MatchId(), TEAM));
    }

    @Test
    void synchronousAnswerIsUsed() {
        List<de.rwth.matchday.lineup.domain.model.team.PlayerId> ranking = P.subList(2, 8);
        when(advisor.requestAdvice(any())).thenReturn(Optional.of(new LineupAdvice(ranking, "Begründung")));

        LineupRecommendation recommendation = request();

        assertThat(recommendation.getStatus()).isEqualTo(RecommendationStatus.COMPLETED);
        assertThat(recommendation.getSource()).isEqualTo(RecommendationSource.AI);
        ArgumentCaptor<LineupAdvisorPort.AdviceRequest> adviceRequest = ArgumentCaptor.forClass(LineupAdvisorPort.AdviceRequest.class);
        verify(advisor).requestAdvice(adviceRequest.capture());
        assertThat(adviceRequest.getValue().candidates()).hasSize(8);
        assertThat(adviceRequest.getValue().candidates().get(0).name()).isEqualTo("Anton Albers");
        assertThat(adviceRequest.getValue().candidates().get(1).name()).isNull();
    }

    @Test
    void unavailableAiServiceUsesFallback() {
        when(advisor.requestAdvice(any())).thenThrow(new LineupAdvisorPort.AdvisorUnavailableException("connection refused", null));

        LineupRecommendation recommendation = request();

        assertThat(recommendation.getSource()).isEqualTo(RecommendationSource.FALLBACK);
        assertThat(recommendation.getComposition().singles()).isEqualTo(P.subList(0, 6));
    }

    @Test
    void asynchronousAnswerCompletesPendingRecommendationOnce() {
        when(advisor.requestAdvice(any())).thenReturn(Optional.empty());
        LineupRecommendation recommendation = request();
        assertThat(service.getRecommendation(recommendation.getId()).getStatus()).isEqualTo(RecommendationStatus.PENDING);

        assertThat(service.completeWithAdvice(recommendation.getId(), new LineupAdvice(P.subList(2, 8), "spät"))).isTrue();
        // duplicate message (at-least-once delivery) is ignored
        assertThat(service.completeWithAdvice(recommendation.getId(), new LineupAdvice(P.subList(0, 6), "doppelt"))).isFalse();
        assertThat(service.getRecommendation(recommendation.getId()).getRationale()).isEqualTo("spät");
        assertThat(service.completeWithAdvice(new RecommendationId(), new LineupAdvice(P, "unbekannt"))).isFalse();
    }

    @Test
    void overdueRecommendationGetsFallback() throws InterruptedException {
        when(advisor.requestAdvice(any())).thenReturn(Optional.empty());
        LineupRecommendation recommendation = request();
        Thread.sleep(5); // timeout is 0

        assertThat(service.completeOverdueRecommendations()).isEqualTo(1);
        assertThat(service.getRecommendation(recommendation.getId()).getSource()).isEqualTo(RecommendationSource.FALLBACK);
        // the late AI answer is ignored
        assertThat(service.completeWithAdvice(recommendation.getId(), new LineupAdvice(P.subList(2, 8), "zu spät"))).isFalse();
    }

    // checks of a planned lineup (use cases 1 and 2)

    private Lineup plannedLineup() {
        Lineup lineup = Lineup.propose(new MatchId(), SIX_PLAYER_SQUAD, Availability.unknown(), validSixPlayerComposition(), P.get(0));
        lineups.saveLineup(lineup);
        return lineup;
    }

    private static final List<PlayerId> PLAYER_2_FIRST = List.of(P.get(1), P.get(0), P.get(2), P.get(3), P.get(4), P.get(5));

    @Test
    void checkSendsRankingAndPlannedSinglesAndPublishesSuggestedChange() {
        Lineup lineup = plannedLineup();
        PlayerRankingEntry player2 = new PlayerRankingEntry(1, P.get(1), 2, 0, 1, 0);
        when(loadPlayerRankingPort.loadPlayerRanking(TEAM)).thenReturn(new PlayerRanking(TEAM, List.of(player2)));
        when(advisor.requestAdvice(any())).thenReturn(Optional.of(new LineupAdvice(PLAYER_2_FIRST, "Bilanz 2:0")));

        LineupRecommendation check = service.check(new CheckLineupCommand(lineup.getId(), P.get(0)));

        assertThat(check.getVerdict()).isEqualTo(CheckVerdict.CHANGE_SUGGESTED);
        ArgumentCaptor<LineupAdvisorPort.AdviceRequest> adviceRequest = ArgumentCaptor.forClass(LineupAdvisorPort.AdviceRequest.class);
        verify(advisor).requestAdvice(adviceRequest.capture());
        assertThat(adviceRequest.getValue().plannedSingles()).isEqualTo(P.subList(0, 6));
        assertThat(adviceRequest.getValue().candidates().get(1).ranking()).isEqualTo(player2);
        assertThat(adviceRequest.getValue().candidates().get(0).ranking()).isNull();
        verify(publishLineupEventPort).publishLineupChangeSuggested(argThat(event -> event.lineupId().equals(lineup.getId())
                && event.trigger() == RecommendationTrigger.CHECK_REQUESTED && event.changes().size() == 2));
        assertThat(service.getRecommendationsForLineup(lineup.getId())).containsExactly(check);
    }

    @Test
    void checkWorksWithoutRankingService() {
        Lineup lineup = plannedLineup();
        when(loadPlayerRankingPort.loadPlayerRanking(TEAM)).thenThrow(new ExternalServiceUnavailableException("ranking-service", null));
        when(advisor.requestAdvice(any())).thenReturn(Optional.of(new LineupAdvice(P, "passt")));

        LineupRecommendation check = service.check(new CheckLineupCommand(lineup.getId(), P.get(0)));

        assertThat(check.getVerdict()).isEqualTo(CheckVerdict.KEEP_PLANNED);
        verify(publishLineupEventPort, never()).publishLineupChangeSuggested(any());
    }

    @Test
    void rankingUpdateChecksOnlyOpenLineupsOfOtherMatchesWithTheRankingOfTheEvent() {
        Lineup nextMatch = plannedLineup();
        Lineup playedMatch = plannedLineup();
        Lineup confirmed = plannedLineup();
        confirmed.review(P.get(1));
        confirmed.confirm(P.get(0));
        Lineup rejected = plannedLineup();
        rejected.reject(P.get(1), new RejectionReason("andere Aufstellung"));
        TeamId otherTeam = new TeamId();
        lineups.saveLineup(Lineup.propose(new MatchId(), new Squad(otherTeam, MatchFormat.SIX_PLAYER, P), Availability.unknown(),
                validSixPlayerComposition(), P.get(0)));
        PlayerRanking ranking = new PlayerRanking(TEAM, List.of(new PlayerRankingEntry(1, P.get(1), 2, 0, 0, 0)));
        when(advisor.requestAdvice(any())).thenReturn(Optional.of(new LineupAdvice(PLAYER_2_FIRST, "Bilanz")));

        List<LineupRecommendation> checks = service.checkOpenLineups(new RankingUpdatedCommand(TEAM, playedMatch.getMatchId(), ranking));

        assertThat(checks).singleElement().satisfies(check -> {
            assertThat(check.getPlanned().lineupId()).isEqualTo(nextMatch.getId());
            assertThat(check.getTriggeringMatchId()).isEqualTo(playedMatch.getMatchId());
        });
        verifyNoInteractions(loadPlayerRankingPort);
        verify(publishLineupEventPort).publishLineupChangeSuggested(argThat(event -> event.trigger() == RecommendationTrigger.RANKING_UPDATED));
    }

    @Test
    void rankingUpdateChecksTheOtherLineupsIfAvailabilityOfOneMatchIsUnreachable() {
        Lineup unreachable = plannedLineup();
        Lineup reachable = plannedLineup();
        when(loadAvailabilityPort.loadAvailability(unreachable.getMatchId()))
                .thenThrow(new ExternalServiceUnavailableException("availability-service", null));
        when(advisor.requestAdvice(any())).thenReturn(Optional.of(new LineupAdvice(P, "passt")));

        List<LineupRecommendation> checks = service.checkOpenLineups(new RankingUpdatedCommand(TEAM, new MatchId(), PlayerRanking.empty(TEAM)));

        assertThat(checks).singleElement().satisfies(check -> assertThat(check.getPlanned().lineupId()).isEqualTo(reachable.getId()));
    }

    @Test
    void asynchronousCheckPublishesWhenTheAnswerArrives() {
        Lineup lineup = plannedLineup();
        when(advisor.requestAdvice(any())).thenReturn(Optional.empty());
        LineupRecommendation check = service.check(new CheckLineupCommand(lineup.getId(), P.get(0)));
        verify(publishLineupEventPort, never()).publishLineupChangeSuggested(any());

        service.completeWithAdvice(check.getId(), new LineupAdvice(PLAYER_2_FIRST, "spät"));

        verify(publishLineupEventPort).publishLineupChangeSuggested(any());
    }
}
