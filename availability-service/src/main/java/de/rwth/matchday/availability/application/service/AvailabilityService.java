package de.rwth.matchday.availability.application.service;

import de.rwth.matchday.availability.domain.AvailabilityStatus;
import de.rwth.matchday.availability.domain.MatchAvailability;
import de.rwth.matchday.availability.domain.MatchId;
import de.rwth.matchday.availability.domain.PlayerId;
import de.rwth.matchday.availability.domain.TeamId;
import de.rwth.matchday.availability.port.in.GetAvailabilityUseCase;
import de.rwth.matchday.availability.port.in.SendDueLineupAvailabilitiesUseCase;
import de.rwth.matchday.availability.port.in.StartAvailabilityRequestUseCase;
import de.rwth.matchday.availability.port.in.SubmitAvailabilityUseCase;
import de.rwth.matchday.availability.port.out.LoadMatchAvailabilityPort;
import de.rwth.matchday.availability.port.out.LoadTeamPlayersPort;
import de.rwth.matchday.availability.port.out.PublishAvailabilityEventPort;
import de.rwth.matchday.availability.port.out.SaveMatchAvailabilityPort;
import de.rwth.matchday.availability.port.out.SendLineupProposalPort;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AvailabilityService
        implements StartAvailabilityRequestUseCase,
        SubmitAvailabilityUseCase,
        GetAvailabilityUseCase,
        SendDueLineupAvailabilitiesUseCase {

    private static final Logger log = LoggerFactory.getLogger(AvailabilityService.class);
    private static final Duration LINEUP_DEADLINE_LEAD_TIME = Duration.ofDays(7);

    private final LoadMatchAvailabilityPort loadPort;
    private final SaveMatchAvailabilityPort savePort;
    private final LoadTeamPlayersPort teamPlayersPort;
    private final PublishAvailabilityEventPort eventPort;
    private final SendLineupProposalPort lineupProposalPort;
    private final Clock clock;

    public AvailabilityService(
            LoadMatchAvailabilityPort loadPort,
            SaveMatchAvailabilityPort savePort,
            LoadTeamPlayersPort teamPlayersPort,
            PublishAvailabilityEventPort eventPort,
            SendLineupProposalPort lineupProposalPort,
            Clock clock) {
        this.loadPort = loadPort;
        this.savePort = savePort;
        this.teamPlayersPort = teamPlayersPort;
        this.eventPort = eventPort;
        this.lineupProposalPort = lineupProposalPort;
        this.clock = clock;
    }

    @Override
    public MatchAvailability startOrRefresh(StartAvailabilityCommand command) {
        Map<TeamId, Set<PlayerId>> playersByTeam = teamPlayersPort.loadPlayersForTeams(command.teamIds());

        MatchAvailability availability = loadPort.loadByMatchId(command.matchId())
                .map(existing -> {
                    existing.resetForScheduleChange(
                            playersByTeam,
                            command.kickoffAt(),
                            command.matchLocation(),
                            command.homeTeam(),
                            command.guestTeam());
                    return existing;
                })
                .orElseGet(() -> MatchAvailability.start(
                        command.matchId(),
                        playersByTeam,
                        command.kickoffAt(),
                        command.matchLocation(),
                        command.homeTeam(),
                        command.guestTeam()));

        savePort.save(availability);
        eventPort.publishAvailabilityRequested(availability, command.rescheduled());
        return availability;
    }

    @Override
    public MatchAvailability submit(MatchId matchId, PlayerId playerId, AvailabilityStatus status) {
        MatchAvailability availability = loadPort.loadByMatchId(matchId)
                .orElseThrow(() -> new NoSuchElementException("No availability workflow for match: " + matchId.value()));

        var outcome = availability.recordResponse(playerId, status);
        savePort.save(availability);

        if (outcome.justCompleted()) {
            eventPort.publishAllAvailabilitiesCollected(availability);
        } else if (outcome.changedAfterCompletion()) {
            eventPort.publishAvailabilityChanged(availability, playerId, status);
        }

        for (TeamId teamId : outcome.teamsToSendToLineup()) {
            sendTeamToLineup(availability, teamId);
        }
        return availability;
    }

    /**
     * Checks each team's earliest upcoming match. Once within 7 days of that first match:
     * 1. Any team player with zero submitted availabilities across all matches is marked UNAVAILABLE for all matches.
     * 2. Sends the first match's available players (and any match now complete for that team) to lineup-service.
     */
    @Override
    public List<MatchId> processDueTeamDeadlines() {
        Instant now = clock.instant();
        List<MatchAvailability> allMatches = loadPort.loadAll();

        Map<TeamId, List<MatchAvailability>> matchesByTeam = new LinkedHashMap<>();
        for (MatchAvailability match : allMatches) {
            for (TeamId teamId : match.getTeamIds()) {
                matchesByTeam.computeIfAbsent(teamId, ignored -> new ArrayList<>()).add(match);
            }
        }

        List<MatchId> sentMatches = new ArrayList<>();
        for (var entry : matchesByTeam.entrySet()) {
            TeamId teamId = entry.getKey();
            List<MatchAvailability> teamMatches = entry.getValue();

            MatchAvailability firstUpcoming = teamMatches.stream()
                    .filter(m -> m.getKickoffAt().isAfter(now))
                    .min(Comparator.comparing(MatchAvailability::getKickoffAt))
                    .orElse(null);

            if (firstUpcoming == null || firstUpcoming.getKickoffAt().isAfter(now.plus(LINEUP_DEADLINE_LEAD_TIME))) {
                continue;
            }

            Set<PlayerId> allTeamPlayers = new LinkedHashSet<>();
            Set<PlayerId> respondedSomewhere = new LinkedHashSet<>();
            for (MatchAvailability m : teamMatches) {
                Set<PlayerId> expected = m.getExpectedPlayersForTeam(teamId);
                allTeamPlayers.addAll(expected);
                for (PlayerId p : expected) {
                    if (m.getResponses().containsKey(p)) {
                        respondedSomewhere.add(p);
                    }
                }
            }
            Set<PlayerId> silentPlayers = new LinkedHashSet<>(allTeamPlayers);
            silentPlayers.removeAll(respondedSomewhere);

            if (!silentPlayers.isEmpty()) {
                for (MatchAvailability m : teamMatches) {
                    if (m.markUnavailableIfMissing(silentPlayers)) {
                        savePort.save(m);
                    }
                }
            }

            if (!firstUpcoming.isSentToLineup(teamId)) {
                sendTeamToLineup(firstUpcoming, teamId);
                sentMatches.add(firstUpcoming.getMatchId());
            }
        }
        return List.copyOf(sentMatches);
    }

    private void sendTeamToLineup(MatchAvailability availability, TeamId teamId) {
        List<PlayerId> available = availability.getAvailablePlayersForTeam(teamId);
        availability.markSentToLineup(teamId);
        savePort.save(availability);

        if (available.isEmpty()) {
            log.warn("No AVAILABLE players for team {} in match {}; skipping lineup proposal",
                    teamId.value(), availability.getMatchId().value());
            return;
        }
        lineupProposalPort.sendProposal(availability.getMatchId(), teamId, available);
    }

    @Override
    public MatchAvailability get(MatchId matchId) {
        return loadPort.loadByMatchId(matchId)
                .orElseThrow(() -> new NoSuchElementException("No availability workflow for match: " + matchId.value()));
    }

    @Override
    public List<PlayerId> findAvailablePlayers(MatchId matchId) {
        return loadPort.loadByMatchId(matchId)
                .map(m -> m.getResponses().entrySet().stream()
                        .filter(e -> e.getValue() == AvailabilityStatus.AVAILABLE)
                        .map(Map.Entry::getKey)
                        .toList())
                .orElse(List.of());
    }
}