package de.rwth.matchday.lineup.application.service;

import de.rwth.matchday.lineup.application.exception.LineupAlreadyExistsForMatchException;
import de.rwth.matchday.lineup.application.exception.LineupNotFoundException;
import de.rwth.matchday.lineup.application.exception.TeamNotFoundException;
import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.lineup.*;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.team.Squad;
import de.rwth.matchday.lineup.port.in.*;
import de.rwth.matchday.lineup.port.out.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Application Service - orchestrates the lineup workflow (R1-R6), the rules themselves live in the domain.
 */
@Service
@RequiredArgsConstructor
public class LineupService implements ProposeLineupUseCase, ReviewLineupUseCase, ConfirmLineupUseCase, RejectLineupUseCase, GetLineupQuery {
    private final LoadLineupPort loadLineupPort;
    private final SaveLineupPort saveLineupPort;
    private final LoadSquadPort loadSquadPort;
    private final LoadAvailabilityPort loadAvailabilityPort;
    private final PublishLineupEventPort publishLineupEventPort;

    @Override
    public synchronized Lineup propose(ProposeLineupCommand command) {
        // R1 - synchronized: the in-memory repository has no unique constraint
        loadLineupPort.loadLineupsForMatch(command.matchId()).stream()
                .filter(Lineup::isActive)
                .findFirst()
                .ifPresent(existing -> {
                    throw new LineupAlreadyExistsForMatchException(command.matchId(), existing.getId());
                });
        Squad squad = loadSquadPort.loadSquad(command.teamId());
        if (squad == null) {
            throw new TeamNotFoundException(command.teamId());
        }
        Availability availability = loadAvailabilityPort.loadAvailability(Lineup.availabilityMatchId(command.matchId(), command.scheduleId()));
        Lineup lineup = Lineup.propose(command.matchId(), command.scheduleId(), squad, availability,
                new LineupComposition(command.singles(), command.doubles()), command.proposedBy());
        saveLineupPort.saveLineup(lineup);
        return lineup;
    }

    @Override
    public Lineup review(ReviewLineupCommand command) {
        Lineup lineup = loadLineup(command.lineupId());
        lineup.review(command.reviewedBy());
        saveLineupPort.saveLineup(lineup);
        return lineup;
    }

    @Override
    public Lineup confirm(ConfirmLineupCommand command) {
        Lineup lineup = loadLineup(command.lineupId());
        LineupConfirmed event = lineup.confirm(command.confirmedBy());
        saveLineupPort.saveLineup(lineup);
        // published after the state change was stored; without a database there is no transactional outbox yet
        publishLineupEventPort.publishLineupConfirmed(event);
        return lineup;
    }

    @Override
    public Lineup reject(RejectLineupCommand command) {
        Lineup lineup = loadLineup(command.lineupId());
        lineup.reject(command.rejectedBy(), command.reason());
        saveLineupPort.saveLineup(lineup);
        return lineup;
    }

    @Override
    public Lineup getLineup(LineupId lineupId) {
        return loadLineup(lineupId);
    }

    @Override
    public List<Lineup> getLineupsForMatch(MatchId matchId) {
        return loadLineupPort.loadLineupsForMatch(matchId);
    }

    // helpers
    private Lineup loadLineup(LineupId lineupId) {
        Lineup lineup = loadLineupPort.loadLineup(lineupId);
        if (lineup == null) {
            throw new LineupNotFoundException(lineupId);
        }
        return lineup;
    }
}
