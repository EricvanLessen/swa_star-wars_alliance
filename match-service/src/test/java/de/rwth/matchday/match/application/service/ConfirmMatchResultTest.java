/**package de.rwth.matchday.match.application.service;

import de.rwth.matchday.match.domain.model.exception.MatchResultNotDecidedException;
import de.rwth.matchday.match.domain.model.match.Match;
import de.rwth.matchday.match.domain.model.match.MatchFormat;
import de.rwth.matchday.match.domain.model.match.MatchResult;
import de.rwth.matchday.match.domain.model.match.OpponentTeam;
import de.rwth.matchday.match.domain.model.match.Team;
import de.rwth.matchday.match.domain.model.match.Venue;
import de.rwth.matchday.match.port.out.DeleteMatchPort;
import de.rwth.matchday.match.port.out.LoadMatchPort;
import de.rwth.matchday.match.port.out.MatchCreatedPublisher;
import de.rwth.matchday.match.port.out.MatchResultConfirmedPublisher;
import de.rwth.matchday.match.port.out.PlayerPort;
import de.rwth.matchday.match.port.out.UpdateMatchPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ConfirmMatchResultTest {
    private final LoadMatchPort loadMatchPort = mock(LoadMatchPort.class);
    private final UpdateMatchPort updateMatchPort = mock(UpdateMatchPort.class);
    private final MatchResultConfirmedPublisher publisher = mock(MatchResultConfirmedPublisher.class);
    private MatchService service;

    @BeforeEach
    void setUp() {
        service = new MatchService(loadMatchPort, updateMatchPort, mock(DeleteMatchPort.class), mock(PlayerPort.class), mock(MatchCreatedPublisher.class), publisher);
    }

    @Test
    void confirmedResultIsSavedBeforeItIsPublished() {
        Match match = newMatch();
        match.triggerWalkover(MatchResult.OWN_WIN);
        when(loadMatchPort.loadMatch(match.getId())).thenReturn(match);

        service.confirmResult(match.getId());

        InOrder order = inOrder(updateMatchPort, publisher);
        order.verify(updateMatchPort).saveMatch(match);
        order.verify(publisher).publishMatchResultConfirmed(match);
    }

    @Test
    void openResultIsNeitherSavedNorPublished() {
        Match match = newMatch();
        when(loadMatchPort.loadMatch(any())).thenReturn(match);

        assertThrows(MatchResultNotDecidedException.class, () -> service.confirmResult(match.getId()));

        verifyNoInteractions(updateMatchPort, publisher);
    }

    private static Match newMatch() {
        return new Match(LocalDate.of(2026, 9, 12), new OpponentTeam("TTC Gegner"), new Team(UUID.randomUUID()), MatchFormat.FOUR_PLAYER, Venue.HOME);
    }
}
*/