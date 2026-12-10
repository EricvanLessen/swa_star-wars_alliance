package de.rwth.matchday.lineup.domain;

import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.exception.*;
import de.rwth.matchday.lineup.domain.model.lineup.*;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static de.rwth.matchday.lineup.TestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import de.rwth.matchday.common.exceptions.DomainException;

class LineupTest {

    private Lineup propose(LineupComposition composition) {
        return Lineup.propose(new MatchId(), SIX_PLAYER_SQUAD, Availability.unknown(), composition, P.get(0));
    }

    private Lineup proposeWithDoubles(DoublesPair... doubles) {
        return propose(new LineupComposition(P.subList(0, 6), List.of(doubles)));
    }

    @Test
    void validProposal() {
        Lineup lineup = propose(validSixPlayerComposition());
        assertThat(lineup.getStatus()).isEqualTo(LineupStatus.PROPOSED);
        assertThat(lineup.isActive()).isTrue();
    }

    @Test
    void wrongNumberOfPlayers() {
        assertThatThrownBy(() -> propose(new LineupComposition(P.subList(0, 4), List.of(pair(1, 2), pair(3, 4)))))
                .isInstanceOf(WrongNumberOfPlayersException.class);
    }

    @Test
    void duplicatePlayer() {
        List<PlayerId> singles = List.of(P.get(0), P.get(1), P.get(2), P.get(3), P.get(4), P.get(0));
        assertThatThrownBy(() -> propose(new LineupComposition(singles, List.of(pair(1, 2), pair(3, 4), pair(5, 6)))))
                .isInstanceOf(DuplicatePlayerException.class);
    }

    @Test
    void playerOutsideSquad() {
        List<PlayerId> singles = List.of(P.get(0), P.get(1), P.get(2), P.get(3), P.get(4), new PlayerId());
        assertThatThrownBy(() -> propose(new LineupComposition(singles, List.of())))
                .isInstanceOf(PlayerNotInSquadException.class);
    }

    @Test
    void unavailablePlayer() {
        Availability withoutPlayer3 = Availability.of(Set.of(P.get(0), P.get(1), P.get(3), P.get(4), P.get(5), P.get(6)));
        assertThatThrownBy(() -> Lineup.propose(new MatchId(), SIX_PLAYER_SQUAD, withoutPlayer3, validSixPlayerComposition(), P.get(0)))
                .isInstanceOf(PlayerNotAvailableException.class);
    }

    @Test
    void proposerMustBeTeamMember() {
        assertThatThrownBy(() -> Lineup.propose(new MatchId(), SIX_PLAYER_SQUAD, Availability.unknown(), validSixPlayerComposition(), new PlayerId()))
                .isInstanceOf(NotATeamMemberException.class);
    }

    @Test
    void doublesRules() {
        // wrong number of pairs
        assertThatThrownBy(() -> proposeWithDoubles(pair(1, 2), pair(3, 4))).isInstanceOf(InvalidDoublesException.class);
        // player in two pairs (WO E 5.5)
        assertThatThrownBy(() -> proposeWithDoubles(pair(1, 2), pair(1, 3), pair(5, 6))).isInstanceOf(InvalidDoublesException.class);
        // player 7 is not lined up
        assertThatThrownBy(() -> proposeWithDoubles(pair(1, 2), pair(3, 4), pair(5, 7))).isInstanceOf(InvalidDoublesException.class);
    }

    @Test
    void doubles2And3OrderedByPlatzziffer() {
        // doubles 1 is free: 5+6 first is allowed, then 3 (1+2) before 7 (3+4)
        assertThat(proposeWithDoubles(pair(5, 6), pair(1, 2), pair(3, 4)).getStatus()).isEqualTo(LineupStatus.PROPOSED);
        // 11 before 7 is wrong (WO E 5.2)
        assertThatThrownBy(() -> proposeWithDoubles(pair(1, 2), pair(5, 6), pair(3, 4))).isInstanceOf(InvalidDoublesException.class);
        // equal Platzziffer 7: the pair with the best placed player (1+6) comes first
        assertThatThrownBy(() -> proposeWithDoubles(pair(3, 4), pair(2, 5), pair(1, 6))).isInstanceOf(InvalidDoublesException.class);
        assertThat(proposeWithDoubles(pair(3, 4), pair(1, 6), pair(2, 5)).getStatus()).isEqualTo(LineupStatus.PROPOSED);
    }

    @Test
    void lifeCycleWithFourEyesPrinciple() {
        Lineup lineup = propose(validSixPlayerComposition());
        assertThatThrownBy(() -> lineup.confirm(P.get(0))).isInstanceOf(IllegalLineupTransitionException.class);
        assertThatThrownBy(() -> lineup.review(P.get(0))).isInstanceOf(ReviewerMustDifferFromProposerException.class);
        assertThatThrownBy(() -> lineup.review(new PlayerId())).isInstanceOf(NotATeamMemberException.class);

        lineup.review(P.get(7));
        assertThatThrownBy(() -> lineup.confirm(P.get(7))).isInstanceOf(OnlyProposerCanConfirmException.class);

        LineupConfirmed event = lineup.confirm(P.get(0));
        assertThat(lineup.getStatus()).isEqualTo(LineupStatus.CONFIRMED);
        assertThat(event.lineupId()).isEqualTo(lineup.getId());
        assertThat(event.composition()).isEqualTo(lineup.getComposition());
        assertThatThrownBy(() -> lineup.reject(P.get(1), new RejectionReason("zu spät"))).isInstanceOf(IllegalLineupTransitionException.class);
    }

    @Test
    void rejection() {
        Lineup lineup = propose(validSixPlayerComposition());
        lineup.reject(P.get(1), new RejectionReason("  Spieler 3 ist verletzt  "));
        assertThat(lineup.getStatus()).isEqualTo(LineupStatus.REJECTED);
        assertThat(lineup.isActive()).isFalse();
        assertThat(lineup.getRejectionReason().value()).isEqualTo("Spieler 3 ist verletzt");
        assertThatThrownBy(() -> new RejectionReason(" ")).isInstanceOf(InvalidRejectionReasonException.class);
    }

    @Test
    void errorCodesAreNotSwapped() {
        DomainException e = new WrongNumberOfPlayersException(SIX_PLAYER_SQUAD.format(), 4);
        assertThat(e.code()).isEqualTo("WRONG_NUMBER_OF_PLAYERS_EXCEPTION");
        assertThat(e.getMessage()).doesNotContain("_EXCEPTION");
    }
}
