package de.rwth.matchday.lineup.application;

import de.rwth.matchday.lineup.adapter.out.persistence.LineupRepositoryMockup;
import de.rwth.matchday.lineup.application.exception.LineupAlreadyExistsForMatchException;
import de.rwth.matchday.lineup.application.exception.LineupNotFoundException;
import de.rwth.matchday.lineup.application.exception.TeamNotFoundException;
import de.rwth.matchday.lineup.application.service.LineupService;
import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.lineup.*;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.port.in.ConfirmLineupUseCase.ConfirmLineupCommand;
import de.rwth.matchday.lineup.port.in.ProposeLineupUseCase.ProposeLineupCommand;
import de.rwth.matchday.lineup.port.in.RejectLineupUseCase.RejectLineupCommand;
import de.rwth.matchday.lineup.port.in.ReviewLineupUseCase.ReviewLineupCommand;
import de.rwth.matchday.lineup.port.out.LoadAvailabilityPort;
import de.rwth.matchday.lineup.port.out.LoadSquadPort;
import de.rwth.matchday.lineup.port.out.PublishLineupEventPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.UUID;

import static de.rwth.matchday.lineup.TestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LineupServiceTest {
    private final LoadSquadPort loadSquadPort = mock(LoadSquadPort.class);
    private final LoadAvailabilityPort loadAvailabilityPort = mock(LoadAvailabilityPort.class);
    private final PublishLineupEventPort publishLineupEventPort = mock(PublishLineupEventPort.class);
    private LineupService lineupService;
    private final MatchId matchId = new MatchId();

    @BeforeEach
    void setUp() {
        LineupRepositoryMockup repository = new LineupRepositoryMockup();
        lineupService = new LineupService(repository, repository, loadSquadPort, loadAvailabilityPort, publishLineupEventPort);
        when(loadSquadPort.loadSquad(TEAM)).thenReturn(SIX_PLAYER_SQUAD);
        when(loadAvailabilityPort.loadAvailability(any())).thenReturn(Availability.unknown());
    }

    private Lineup propose() {
        LineupComposition composition = validSixPlayerComposition();
        return lineupService.propose(new ProposeLineupCommand(matchId, TEAM, P.get(0), composition.singles(), composition.doubles()));
    }

    @Test
    void onlyOneActiveLineupPerMatch() {
        Lineup first = propose();
        assertThatThrownBy(this::propose).isInstanceOf(LineupAlreadyExistsForMatchException.class);

        // after a rejection a new lineup can be proposed (R1)
        lineupService.reject(new RejectLineupCommand(first.getId(), P.get(1), new RejectionReason("anders")));
        assertThat(propose().getStatus()).isEqualTo(LineupStatus.PROPOSED);
        assertThat(lineupService.getLineupsForMatch(matchId)).hasSize(2);
    }

    @Test
    void confirmationPublishesEvent() {
        UUID scheduleId = UUID.randomUUID();
        LineupComposition composition = validSixPlayerComposition();
        Lineup lineup = lineupService.propose(new ProposeLineupCommand(matchId, TEAM, P.get(0),
                composition.singles(), composition.doubles(), scheduleId));
        verify(loadAvailabilityPort).loadAvailability(new MatchId(scheduleId));
        lineupService.review(new ReviewLineupCommand(lineup.getId(), P.get(1)));
        verifyNoInteractions(publishLineupEventPort);

        lineupService.confirm(new ConfirmLineupCommand(lineup.getId(), P.get(0)));

        ArgumentCaptor<LineupConfirmed> event = ArgumentCaptor.forClass(LineupConfirmed.class);
        verify(publishLineupEventPort).publishLineupConfirmed(event.capture());
        assertThat(event.getValue().matchId()).isEqualTo(matchId);
        assertThat(event.getValue().scheduleId()).isEqualTo(scheduleId);
        assertThat(event.getValue().confirmedBy()).isEqualTo(P.get(0));
        assertThat(lineupService.getLineup(lineup.getId()).getStatus()).isEqualTo(LineupStatus.CONFIRMED);
    }

    @Test
    void unknownTeamAndLineup() {
        LineupComposition composition = validSixPlayerComposition();
        assertThatThrownBy(() -> lineupService.propose(new ProposeLineupCommand(matchId, new TeamId(), P.get(0), composition.singles(), composition.doubles())))
                .isInstanceOf(TeamNotFoundException.class);
        assertThatThrownBy(() -> lineupService.getLineup(new LineupId())).isInstanceOf(LineupNotFoundException.class);
    }
}
