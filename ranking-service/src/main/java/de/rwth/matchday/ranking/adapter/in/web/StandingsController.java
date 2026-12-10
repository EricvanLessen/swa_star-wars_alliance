package de.rwth.matchday.ranking.adapter.in.web;

import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.standing.ConfirmedResult;
import de.rwth.matchday.ranking.domain.model.standing.MatchOutcome;
import de.rwth.matchday.ranking.domain.model.standing.Standing;
import de.rwth.matchday.ranking.domain.model.team.TeamId;
import de.rwth.matchday.ranking.domain.service.StandingsCalculator;
import de.rwth.matchday.ranking.port.in.GetStandingsQuery;
import de.rwth.matchday.ranking.port.in.RecordConfirmedResultUseCase;
import de.rwth.matchday.ranking.port.in.RecordConfirmedResultUseCase.RecordConfirmedResultCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

import static de.rwth.matchday.ranking.adapter.in.web.WebIds.idOrNull;

/**
 * (Incoming) Rest Adapter - provisional club-team standings per season from confirmed team match results.
 * Only a trusted caller should send results after the result-confirmation workflow.
 */
@RestController
@RequestMapping("/rankings")
@RequiredArgsConstructor
public class StandingsController {
    private final RecordConfirmedResultUseCase recordConfirmedResultUseCase;
    private final GetStandingsQuery getStandingsQuery;

    /**
     * idempotent upsert by match id
     */
    @PutMapping("/results/{matchId}")
    public ResultResponse recordResult(@PathVariable UUID matchId, @RequestBody ResultRequest request) {
        return ResultResponse.from(recordConfirmedResultUseCase.recordResult(new RecordConfirmedResultCommand(
                new MatchId(matchId), idOrNull(request.teamId(), TeamId::new), request.season(), request.result())));
    }

    @GetMapping
    public StandingsResponse getStandings(@RequestParam String season) {
        List<StandingResponse> standings = getStandingsQuery.getStandings(season).stream().map(StandingResponse::from).toList();
        return new StandingsResponse(season.strip(), StandingsCalculator.SCORING_RULE, standings);
    }

    public record ResultRequest(String season, UUID teamId, MatchOutcome result) {
    }

    public record ResultResponse(UUID matchId, String season, UUID teamId, MatchOutcome result) {

        static ResultResponse from(ConfirmedResult result) {
            return new ResultResponse(result.matchId().matchId(), result.season(), result.teamId().teamId(), result.outcome());
        }
    }

    public record StandingResponse(UUID teamId, int played, int wins, int draws, int losses, int points, int rank) {

        static StandingResponse from(Standing standing) {
            return new StandingResponse(standing.teamId().teamId(), standing.played(), standing.wins(), standing.draws(),
                    standing.losses(), standing.points(), standing.rank());
        }
    }

    public record StandingsResponse(String season, String scoringRule, List<StandingResponse> standings) {
    }
}
