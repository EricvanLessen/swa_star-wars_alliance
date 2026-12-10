package de.rwth.matchday.lineup.adapter.in.web;

import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.recommendation.PositionChange;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationStatus;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.port.in.GetLineupRecommendationQuery;
import de.rwth.matchday.lineup.port.in.RequestLineupRecommendationUseCase;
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
 * (Incoming) Rest Adapter - lineup suggestion by the AI service (or the rule based fallback).
 * 201 Created: the suggestion is complete. 202 Accepted: the AI service answers asynchronously,
 * poll the Location until status is COMPLETED (async request-reply).
 */
@RestController
@RequestMapping("/lineup-recommendations")
@RequiredArgsConstructor
public class LineupRecommendationController {
    private final RequestLineupRecommendationUseCase requestLineupRecommendationUseCase;
    private final GetLineupRecommendationQuery getLineupRecommendationQuery;

    @PostMapping
    public ResponseEntity<RecommendationResponse> request(@RequestBody RecommendationRequest request) {
        LineupRecommendation recommendation = requestLineupRecommendationUseCase.request(
                new RequestLineupRecommendationUseCase.RequestLineupRecommendationCommand(
                        idOrNull(request.matchId(), MatchId::new), idOrNull(request.teamId(), TeamId::new), request.scheduleId()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(recommendation.getId().recommendationId()).toUri();
        HttpStatus status = recommendation.getStatus() == RecommendationStatus.COMPLETED ? HttpStatus.CREATED : HttpStatus.ACCEPTED;
        return ResponseEntity.status(status).location(location).body(RecommendationResponse.from(recommendation));
    }

    @GetMapping("/{id}")
    public RecommendationResponse get(@PathVariable UUID id) {
        return RecommendationResponse.from(getLineupRecommendationQuery.getRecommendation(new RecommendationId(id)));
    }

    public record RecommendationRequest(UUID matchId, UUID teamId, UUID scheduleId) {
    }

    /**
     * singles/doubles have the same format as ProposeLineupRequest, so a client can propose the suggestion directly.
     * Checks of a planned lineup additionally carry lineupId, plannedSingles, verdict and changes (null otherwise).
     */
    public record RecommendationResponse(UUID id, UUID matchId, UUID teamId, String format, String trigger, String status,
                                         String source, UUID lineupId, UUID requestedBy, UUID triggeredByMatchId,
                                         List<UUID> candidates, List<UUID> plannedSingles, List<UUID> singles,
                                         List<List<UUID>> doubles, String verdict, List<PositionChangeResponse> changes,
                                         String rationale, Instant requestedAt, Instant completedAt) {

        public static RecommendationResponse from(LineupRecommendation recommendation) {
            var status = recommendation.getStatus(); // read first (volatile), then the fields completed before it
            var composition = recommendation.getComposition();
            var planned = recommendation.getPlanned();
            var verdict = recommendation.getVerdict();
            return new RecommendationResponse(recommendation.getId().recommendationId(), recommendation.getMatchId().matchId(),
                    recommendation.getTeamId().teamId(), recommendation.getFormat().name(), recommendation.getTrigger().name(),
                    status.name(), recommendation.getSource() == null ? null : recommendation.getSource().name(),
                    planned == null ? null : planned.lineupId().lineupId(),
                    recommendation.getRequestedBy() == null ? null : recommendation.getRequestedBy().playerId(),
                    recommendation.getTriggeringMatchId() == null ? null : recommendation.getTriggeringMatchId().matchId(),
                    recommendation.getCandidates().stream().map(PlayerId::playerId).toList(),
                    planned == null ? null : planned.composition().singles().stream().map(PlayerId::playerId).toList(),
                    composition == null ? null : composition.singles().stream().map(PlayerId::playerId).toList(),
                    composition == null ? null : composition.doubles().stream().map(LineupController::toIds).toList(),
                    verdict == null ? null : verdict.name(),
                    verdict == null ? null : recommendation.getPositionChanges().stream().map(PositionChangeResponse::from).toList(),
                    recommendation.getRationale(), recommendation.getRequestedAt(), recommendation.getCompletedAt());
        }
    }

    public record PositionChangeResponse(int position, UUID plannedPlayerId, UUID suggestedPlayerId) {

        static PositionChangeResponse from(PositionChange change) {
            return new PositionChangeResponse(change.position(), change.plannedPlayer().playerId(), change.suggestedPlayer().playerId());
        }
    }
}
