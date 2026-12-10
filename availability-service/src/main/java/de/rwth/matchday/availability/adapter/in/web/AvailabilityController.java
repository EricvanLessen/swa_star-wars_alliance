package de.rwth.matchday.availability.adapter.in.web;

import de.rwth.matchday.availability.domain.AvailabilityStatus;
import de.rwth.matchday.availability.domain.MatchAvailability;
import de.rwth.matchday.availability.domain.MatchId;
import de.rwth.matchday.availability.domain.PlayerId;
import de.rwth.matchday.availability.domain.TeamId;
import de.rwth.matchday.availability.port.in.GetAvailabilityUseCase;
import de.rwth.matchday.availability.port.in.SendDueLineupAvailabilitiesUseCase;
import de.rwth.matchday.availability.port.in.StartAvailabilityRequestUseCase;
import de.rwth.matchday.availability.port.in.SubmitAvailabilityUseCase;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/availabilities")
public class AvailabilityController {

    private final StartAvailabilityRequestUseCase startUseCase;
    private final SubmitAvailabilityUseCase submitUseCase;
    private final GetAvailabilityUseCase getUseCase;
    private final SendDueLineupAvailabilitiesUseCase deadlineUseCase;

    public AvailabilityController(
            StartAvailabilityRequestUseCase startUseCase,
            SubmitAvailabilityUseCase submitUseCase,
            GetAvailabilityUseCase getUseCase,
            SendDueLineupAvailabilitiesUseCase deadlineUseCase) {
        this.startUseCase = startUseCase;
        this.submitUseCase = submitUseCase;
        this.getUseCase = getUseCase;
        this.deadlineUseCase = deadlineUseCase;
    }

    public record StartRequestDto(
            Set<UUID> teamIds,
            Instant kickoffAt,
            String matchLocation,
            String homeTeam,
            String guestTeam,
            boolean rescheduled) {}

    public record SubmitStatusDto(AvailabilityStatus status) {}

    public record AvailablePlayersResponse(UUID matchId, List<UUID> playerIds) {}

    public record AvailabilityResponse(
            UUID matchId,
            Set<UUID> teamIds,
            Set<UUID> expectedPlayers,
            Instant kickoffAt,
            String matchLocation,
            String homeTeam,
            String guestTeam,
            MatchAvailability.WorkflowState state,
            Map<UUID, AvailabilityStatus> responses,
            Set<UUID> missingPlayers) {

        static AvailabilityResponse from(MatchAvailability m) {
            Map<UUID, AvailabilityStatus> mappedResponses = new LinkedHashMap<>();
            m.getResponses().forEach((playerId, status) -> mappedResponses.put(playerId.value(), status));

            return new AvailabilityResponse(
                    m.getMatchId().value(),
                    m.getTeamIds().stream().map(TeamId::value).collect(Collectors.toUnmodifiableSet()),
                    m.getExpectedPlayers().stream().map(PlayerId::value).collect(Collectors.toUnmodifiableSet()),
                    m.getKickoffAt(),
                    m.getMatchLocation(),
                    m.getHomeTeam(),
                    m.getGuestTeam(),
                    m.getState(),
                    mappedResponses,
                    m.getMissingPlayers().stream().map(PlayerId::value).collect(Collectors.toUnmodifiableSet()));
        }
    }

    @PostMapping("/{matchId}/request")
    public ResponseEntity<AvailabilityResponse> startRequest(
            @PathVariable UUID matchId,
            @RequestBody StartRequestDto body) {
        if (body == null || body.teamIds() == null || body.teamIds().isEmpty()) {
            throw new IllegalArgumentException("teamIds must not be empty");
        }
        Set<TeamId> teamIds = body.teamIds().stream().map(TeamId::new).collect(Collectors.toUnmodifiableSet());
        var command = new StartAvailabilityRequestUseCase.StartAvailabilityCommand(
                new MatchId(matchId),
                teamIds,
                body.kickoffAt(),
                body.matchLocation(),
                body.homeTeam(),
                body.guestTeam(),
                body.rescheduled());

        MatchAvailability started = startUseCase.startOrRefresh(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(AvailabilityResponse.from(started));
    }

    @PutMapping("/{matchId}/players/{playerId}")
    public AvailabilityResponse submitAvailability(
            @PathVariable UUID matchId,
            @PathVariable UUID playerId,
            @RequestBody SubmitStatusDto body) {
        if (body == null || body.status() == null) {
            throw new IllegalArgumentException("status is required (AVAILABLE, UNAVAILABLE, MAYBE)");
        }
        MatchAvailability updated = submitUseCase.submit(
                new MatchId(matchId), new PlayerId(playerId), body.status());
        return AvailabilityResponse.from(updated);
    }

    /** Compatibility read endpoint consumed by player-service's HttpAvailabilityAdapter. */
    @GetMapping("/matches/{matchId}")
    public AvailablePlayersResponse getAvailablePlayers(@PathVariable UUID matchId) {
        List<UUID> availableIds = getUseCase.findAvailablePlayers(new MatchId(matchId))
                .stream()
                .map(PlayerId::value)
                .toList();
        return new AvailablePlayersResponse(matchId, availableIds);
    }

    @GetMapping("/{matchId}")
    public AvailabilityResponse getAvailability(@PathVariable UUID matchId) {
        return AvailabilityResponse.from(getUseCase.get(new MatchId(matchId)));
    }

    /** Convenience endpoint to trigger the 1-week deadline check immediately during demos. */
    @PostMapping("/deadlines/trigger")
    public List<UUID> triggerDeadlines() {
        return deadlineUseCase.processDueTeamDeadlines().stream()
                .map(MatchId::value)
                .toList();
    }
}