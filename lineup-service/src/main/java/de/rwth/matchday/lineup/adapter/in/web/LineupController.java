package de.rwth.matchday.lineup.adapter.in.web;

import de.rwth.matchday.lineup.domain.model.lineup.DoublesPair;
import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.lineup.RejectionReason;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationStatus;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.port.in.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static de.rwth.matchday.lineup.adapter.in.web.WebIds.idOrNull;

/**
 * (Incoming) Rest Adapter for the frontend and other services (e.g. match-service: GET /lineups?matchId=).
 * Life cycle: POST /lineups (PROPOSED) -> /review (REVIEWED) -> /confirmation (CONFIRMED), or /rejection (REJECTED).
 */
@RestController
@RequestMapping("/lineups")
@RequiredArgsConstructor
public class LineupController {
    private final ProposeLineupUseCase proposeLineupUseCase;
    private final ReviewLineupUseCase reviewLineupUseCase;
    private final ConfirmLineupUseCase confirmLineupUseCase;
    private final RejectLineupUseCase rejectLineupUseCase;
    private final GetLineupQuery getLineupQuery;
    private final CheckLineupUseCase checkLineupUseCase;
    private final GetLineupRecommendationQuery getLineupRecommendationQuery;

    /**
     * propose a lineup for a match
     *
     * @return 201 Created with Location of the new lineup
     */
    @PostMapping
    public ResponseEntity<LineupResponse> propose(@RequestBody ProposeLineupRequest request) {
        Lineup lineup = proposeLineupUseCase.propose(request.toCommand());
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                        .buildAndExpand(lineup.getId().lineupId()).toUri())
                .body(LineupResponse.from(lineup));
    }

    @GetMapping("/{id}")
    public LineupResponse get(@PathVariable UUID id) {
        return LineupResponse.from(getLineupQuery.getLineup(new LineupId(id)));
    }

    /**
     * all lineups of a match (at most one is not REJECTED)
     */
    @GetMapping
    public List<LineupResponse> getForMatch(@RequestParam UUID matchId) {
        return getLineupQuery.getLineupsForMatch(new MatchId(matchId)).stream().map(LineupResponse::from).toList();
    }

    @PostMapping("/{id}/review")
    public LineupResponse review(@PathVariable UUID id, @RequestBody ReviewRequest request) {
        return LineupResponse.from(reviewLineupUseCase.review(
                new ReviewLineupUseCase.ReviewLineupCommand(new LineupId(id), idOrNull(request.reviewedBy(), PlayerId::new))));
    }

    @PostMapping("/{id}/confirmation")
    public LineupResponse confirm(@PathVariable UUID id, @RequestBody ConfirmRequest request) {
        return LineupResponse.from(confirmLineupUseCase.confirm(
                new ConfirmLineupUseCase.ConfirmLineupCommand(new LineupId(id), idOrNull(request.confirmedBy(), PlayerId::new))));
    }

    @PostMapping("/{id}/rejection")
    public LineupResponse reject(@PathVariable UUID id, @RequestBody RejectRequest request) {
        return LineupResponse.from(rejectLineupUseCase.reject(
                new RejectLineupUseCase.RejectLineupCommand(new LineupId(id), idOrNull(request.rejectedBy(), PlayerId::new),
                        new RejectionReason(request.reason()))));
    }

    /**
     * use case 2: a team member asks the AI service whether the planned lineup is good.
     * The check is a lineup recommendation: 201 Created if complete, 202 Accepted if the AI service answers
     * asynchronously - poll the Location (/lineup-recommendations/{id}) until status is COMPLETED.
     */
    @PostMapping("/{id}/checks")
    public ResponseEntity<LineupRecommendationController.RecommendationResponse> check(@PathVariable UUID id,
                                                                                         @RequestBody CheckRequest request) {
        LineupRecommendation check = checkLineupUseCase.check(
                new CheckLineupUseCase.CheckLineupCommand(new LineupId(id), idOrNull(request.requestedBy(), PlayerId::new)));
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath().path("/lineup-recommendations/{id}")
                .buildAndExpand(check.getId().recommendationId()).toUri();
        HttpStatus status = check.getStatus() == RecommendationStatus.COMPLETED ? HttpStatus.CREATED : HttpStatus.ACCEPTED;
        return ResponseEntity.status(status).location(location).body(LineupRecommendationController.RecommendationResponse.from(check));
    }

    /**
     * all checks of a lineup (on request and after ranking updates, use case 1), oldest first
     */
    @GetMapping("/{id}/checks")
    public List<LineupRecommendationController.RecommendationResponse> getChecks(@PathVariable UUID id) {
        return getLineupRecommendationQuery.getRecommendationsForLineup(new LineupId(id)).stream()
                .map(LineupRecommendationController.RecommendationResponse::from).toList();
    }

    //propose Lineup Message - singles: index = position, doubles: [[a, b], ...] index = position
    public record ProposeLineupRequest(UUID matchId, UUID teamId, UUID proposedBy, List<UUID> singles,
                                       List<List<UUID>> doubles, UUID scheduleId) {

        ProposeLineupUseCase.ProposeLineupCommand toCommand() {
            return new ProposeLineupUseCase.ProposeLineupCommand(idOrNull(matchId, MatchId::new), idOrNull(teamId, TeamId::new),
                    idOrNull(proposedBy, PlayerId::new),
                    singles == null ? null : singles.stream().map(playerId -> idOrNull(playerId, PlayerId::new)).toList(),
                    doubles == null ? null : doubles.stream().map(LineupController::toDoublesPair).toList(),
                    scheduleId);
        }
    }

    public record ReviewRequest(UUID reviewedBy) {
    }

    public record CheckRequest(UUID requestedBy) {
    }

    public record ConfirmRequest(UUID confirmedBy) {
    }

    public record RejectRequest(UUID rejectedBy, String reason) {
    }

    public record LineupResponse(UUID id, UUID matchId, UUID teamId, String format, String status,
                                 List<UUID> singles, List<List<UUID>> doubles,
                                 UUID proposedBy, Instant proposedAt, UUID reviewedBy,
                                 UUID confirmedBy, Instant confirmedAt, UUID rejectedBy, String rejectionReason,
                                 UUID scheduleId) {

        public static LineupResponse from(Lineup lineup) {
            return new LineupResponse(lineup.getId().lineupId(), lineup.getMatchId().matchId(), lineup.getTeamId().teamId(),
                    lineup.getFormat().name(), lineup.getStatus().name(),
                    lineup.getComposition().singles().stream().map(PlayerId::playerId).toList(),
                    lineup.getComposition().doubles().stream().map(LineupController::toIds).toList(),
                    lineup.getProposedBy().playerId(), lineup.getProposedAt(), uuid(lineup.getReviewedBy()),
                    uuid(lineup.getConfirmedBy()), lineup.getConfirmedAt(), uuid(lineup.getRejectedBy()),
                    lineup.getRejectionReason() == null ? null : lineup.getRejectionReason().value(), lineup.getScheduleId());
        }
    }

    static DoublesPair toDoublesPair(List<UUID> players) {
        return DoublesPair.of(players == null ? null : players.stream().map(playerId -> idOrNull(playerId, PlayerId::new)).toList());
    }

    static List<UUID> toIds(DoublesPair pair) {
        return pair.players().stream().map(PlayerId::playerId).toList();
    }

    private static UUID uuid(PlayerId playerId) {
        return playerId == null ? null : playerId.playerId();
    }
}
