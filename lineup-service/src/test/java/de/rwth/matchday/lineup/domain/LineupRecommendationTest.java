package de.rwth.matchday.lineup.domain;

import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.exception.LineupNotOpenException;
import de.rwth.matchday.lineup.domain.model.exception.NotATeamMemberException;
import de.rwth.matchday.lineup.domain.model.exception.NotEnoughAvailablePlayersException;
import de.rwth.matchday.lineup.domain.model.exception.RecommendationAlreadyCompletedException;
import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.lineup.LineupComposition;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.recommendation.*;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static de.rwth.matchday.lineup.TestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineupRecommendationTest {

    private LineupRecommendation request() {
        return LineupRecommendation.request(new MatchId(), SIX_PLAYER_SQUAD, Availability.unknown());
    }

    @Test
    void validAdviceIsUsed() {
        LineupRecommendation recommendation = request();
        List<PlayerId> ranking = List.of(P.get(7), P.get(6), P.get(5), P.get(4), P.get(3), P.get(2));
        recommendation.completeWithAdvice(new LineupAdvice(ranking, "Formkurve"));

        assertThat(recommendation.getStatus()).isEqualTo(RecommendationStatus.COMPLETED);
        assertThat(recommendation.getSource()).isEqualTo(RecommendationSource.AI);
        assertThat(recommendation.getComposition().singles()).isEqualTo(ranking);
        assertThat(recommendation.getComposition().doubles()).containsExactly(pair(8, 7), pair(6, 5), pair(4, 3));
        assertThat(recommendation.getRationale()).isEqualTo("Formkurve");
    }

    @Test
    void invalidAdviceFallsBackToSquadOrder() {
        // the LLM invents a player
        LineupRecommendation recommendation = request();
        List<PlayerId> ranking = List.of(P.get(0), P.get(1), P.get(2), P.get(3), P.get(4), new PlayerId());
        recommendation.completeWithAdvice(new LineupAdvice(ranking, "erfunden"));

        assertThat(recommendation.getSource()).isEqualTo(RecommendationSource.FALLBACK);
        assertThat(recommendation.getComposition().singles()).isEqualTo(P.subList(0, 6));
        assertThat(recommendation.getRationale()).contains("KI-Antwort verworfen");
    }

    @Test
    void tooShortAdviceFallsBack() {
        LineupRecommendation recommendation = request();
        recommendation.completeWithAdvice(new LineupAdvice(List.of(P.get(0)), "zu kurz"));
        assertThat(recommendation.getSource()).isEqualTo(RecommendationSource.FALLBACK);
    }

    @Test
    void onlyAvailablePlayersAreCandidates() {
        Availability availability = Availability.of(Set.of(P.get(1), P.get(2), P.get(3), P.get(4), P.get(5), P.get(6)));
        LineupRecommendation recommendation = LineupRecommendation.request(new MatchId(), SIX_PLAYER_SQUAD, availability);
        assertThat(recommendation.getCandidates()).isEqualTo(P.subList(1, 7));

        Availability onlyFive = Availability.of(Set.of(P.get(1), P.get(2), P.get(3), P.get(4), P.get(5)));
        assertThatThrownBy(() -> LineupRecommendation.request(new MatchId(), SIX_PLAYER_SQUAD, onlyFive))
                .isInstanceOf(NotEnoughAvailablePlayersException.class);
    }

    @Test
    void completedOnlyOnce() {
        LineupRecommendation recommendation = request();
        recommendation.completeWithFallback("Test");
        assertThatThrownBy(() -> recommendation.completeWithFallback("nochmal"))
                .isInstanceOf(RecommendationAlreadyCompletedException.class);
        assertThat(recommendation.isOverdue(recommendation.getRequestedAt().plusSeconds(60), Duration.ofSeconds(20))).isFalse();
    }

    @Test
    void overdueWhenPendingTooLong() {
        LineupRecommendation recommendation = request();
        assertThat(recommendation.isOverdue(recommendation.getRequestedAt().plusSeconds(19), Duration.ofSeconds(20))).isFalse();
        assertThat(recommendation.isOverdue(recommendation.getRequestedAt().plusSeconds(21), Duration.ofSeconds(20))).isTrue();
    }

    // checks of a planned lineup (use cases 1 and 2)

    // doubles 1 is free (WO E 5.2): the captain planned 1+4 instead of the default 1+2
    private static final LineupComposition PLANNED = new LineupComposition(P.subList(0, 6), List.of(pair(1, 4), pair(2, 3), pair(5, 6)));

    private Lineup plannedLineup() {
        return Lineup.propose(new MatchId(), SIX_PLAYER_SQUAD, Availability.unknown(), PLANNED, P.get(0));
    }

    @Test
    void checkKeepsPlannedLineupIncludingDoublesIfAiAgrees() {
        LineupRecommendation check = LineupRecommendation.checkOnRequest(plannedLineup(), SIX_PLAYER_SQUAD, Availability.unknown(), P.get(0));

        Optional<LineupChangeSuggested> event = check.completeWithAdvice(new LineupAdvice(P, "passt"));

        assertThat(check.getVerdict()).isEqualTo(CheckVerdict.KEEP_PLANNED);
        assertThat(check.getComposition()).isEqualTo(PLANNED);
        assertThat(check.getPositionChanges()).isEmpty();
        assertThat(event).isEmpty();
    }

    @Test
    void checkReportsChangedPositionsAndTheDomainEvent() {
        Lineup lineup = plannedLineup();
        MatchId playedMatch = new MatchId();
        LineupRecommendation check = LineupRecommendation.checkAfterRankingUpdate(lineup, SIX_PLAYER_SQUAD, Availability.unknown(), playedMatch);
        List<PlayerId> ranking = List.of(P.get(1), P.get(0), P.get(2), P.get(3), P.get(4), P.get(6));

        Optional<LineupChangeSuggested> event = check.completeWithAdvice(new LineupAdvice(ranking, "Bilanz"));

        assertThat(check.getVerdict()).isEqualTo(CheckVerdict.CHANGE_SUGGESTED);
        assertThat(check.getPositionChanges()).containsExactly(
                new PositionChange(1, P.get(0), P.get(1)),
                new PositionChange(2, P.get(1), P.get(0)),
                new PositionChange(6, P.get(5), P.get(6)));
        assertThat(event).hasValueSatisfying(changeSuggested -> {
            assertThat(changeSuggested.lineupId()).isEqualTo(lineup.getId());
            assertThat(changeSuggested.trigger()).isEqualTo(RecommendationTrigger.RANKING_UPDATED);
            assertThat(changeSuggested.triggeringMatchId()).isEqualTo(playedMatch);
            assertThat(changeSuggested.suggestion().singles()).isEqualTo(ranking);
        });
    }

    @Test
    void fallbackKeepsPlannedLineupWhileAllItsPlayersAreAvailable() {
        LineupRecommendation check = LineupRecommendation.checkOnRequest(plannedLineup(), SIX_PLAYER_SQUAD, Availability.unknown(), P.get(2));

        assertThat(check.completeWithFallback("Test")).isEmpty();
        assertThat(check.getVerdict()).isEqualTo(CheckVerdict.KEEP_PLANNED);
        assertThat(check.getRationale()).startsWith("Geplante Aufstellung beibehalten");
    }

    @Test
    void fallbackSuggestsChangeIfAPlannedPlayerIsNoLongerAvailable() {
        Availability withoutPlayer1 = Availability.of(Set.copyOf(P.subList(1, 8)));
        LineupRecommendation check = LineupRecommendation.checkOnRequest(plannedLineup(), SIX_PLAYER_SQUAD, withoutPlayer1, P.get(2));

        assertThat(check.completeWithFallback("Test")).isPresent();
        assertThat(check.getVerdict()).isEqualTo(CheckVerdict.CHANGE_SUGGESTED);
        assertThat(check.getComposition().singles()).isEqualTo(P.subList(1, 7));
    }

    @Test
    void onlyOpenLineupsOfTeamMembersAreChecked() {
        Lineup lineup = plannedLineup();
        assertThatThrownBy(() -> LineupRecommendation.checkOnRequest(lineup, SIX_PLAYER_SQUAD, Availability.unknown(), new PlayerId()))
                .isInstanceOf(NotATeamMemberException.class);

        lineup.review(P.get(1));
        lineup.confirm(P.get(0));
        assertThatThrownBy(() -> LineupRecommendation.checkOnRequest(lineup, SIX_PLAYER_SQUAD, Availability.unknown(), P.get(0)))
                .isInstanceOf(LineupNotOpenException.class);
    }

    @Test
    void plainRecommendationHasNoVerdict() {
        LineupRecommendation recommendation = request();
        recommendation.completeWithFallback("Test");
        assertThat(recommendation.getVerdict()).isNull();
        assertThat(recommendation.getTrigger()).isEqualTo(RecommendationTrigger.RECOMMENDATION_REQUESTED);
    }
}
