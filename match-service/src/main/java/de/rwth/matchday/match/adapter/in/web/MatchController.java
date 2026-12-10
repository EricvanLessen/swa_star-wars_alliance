package de.rwth.matchday.match.adapter.in.web;

import de.rwth.matchday.common.exceptions.NotFoundException;
import de.rwth.matchday.match.domain.model.individualmatch.*;
import de.rwth.matchday.match.domain.model.match.*;
import de.rwth.matchday.match.port.in.*;
import de.rwth.matchday.match.port.out.LoadMatchPort;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * (Incoming) Rest Adapter for Frontend and player Service
 */
@RestController
@Primary
@RequestMapping("/matches")
@RequiredArgsConstructor
public class MatchController {
    private final CreateMatchUseCase createMatchUseCase;
    private final UpdateMatchUseCase updateMatchUseCase;
    private final DeleteMatchUseCase deleteMatchUseCase;
    private final AddIndividualMatchUseCase addIndividualMatchUseCase;
    private final LoadMatchPort loadMatchPort;
    private final CancelMatchUseCase cancelMatchUseCase;
    private final WalkoverMatchUseCase walkoverMatchUseCase;
    private final SetScoresUseCase setScoresUseCase;
    private final GetReportDataUseCase getReportDataUseCase;
    private final ConfirmMatchResultUseCase confirmMatchResultUseCase;

    /**
     * create a match
     *
     * @param request create match command message
     * @return some sort of wrapped response of a match
     */
    @PostMapping
    public MatchResponse create(@Valid @RequestBody CreateMatchRequest request) {
        Match match = createMatchUseCase.create(new Match(new OpponentTeam(request.opponent), new Team(request.teamId), MatchFormat.valueOf(request.format), Venue.valueOf(request.venue)));
        return MatchResponse.from(match);
    }

    @GetMapping
    public List<MatchResponse> loadMatches() {
        return loadMatchPort.loadMatches().values().stream().map(MatchResponse::from).toList();
    }

    /**
     * update a match
     *
     * @param request update match command message
     * @return some sort of wrapped response of a match
     */
    @PutMapping("/{id}")
    public MatchResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateMatchRequest request) {
        UpdateMatchUseCase.UpdateMatchCommand updateMatchCommand = new UpdateMatchUseCase.UpdateMatchCommand(new MatchId(id), request.opponent, request.teamId != null ? new Team(request.teamId) : null, request.venue(), request.matchStatus(), request.matchResult(), request.matches().stream().map(UpdateIndividualMatchRequest::to).toList());
        Match match = updateMatchUseCase.update(updateMatchCommand);
        return MatchResponse.from(match);
    }

    @DeleteMapping("/{id}")
    public MatchResponse delete(@PathVariable UUID id) {
        return MatchResponse.from(deleteMatchUseCase.deleteMatch(new MatchId(id)));
    }

    /**
     * get a match
     *
     * @param id matchId of the match requested
     * @return match if id exist null else
     */
    @GetMapping("/{id}")
    public MatchResponse get(@PathVariable MatchId id) {
        Match match = loadMatchPort.loadMatch(id);
        if (match == null) {
            throw new NotFoundException("match does not exist", "MATCH_NOT_FOUND_EXCEPTION");
        }
        return MatchResponse.from(match);
    }

    @PostMapping("/{id}/addIndividualMatch")
    public IndividualMatchResponse post(@PathVariable MatchId id, @Valid @RequestBody AddIndividualMatchRequest request) {
        IndividualMatch individualMatch = new IndividualMatch(MatchType.valueOf(request.type), request.ownPlayers.stream().map(Player::new).toList(), request.OpponentPlayers.stream().map(OpponentPlayer::new).toList(), request.setScores.stream().map(SetScore::parse).toList());
        return IndividualMatchResponse.from(addIndividualMatchUseCase.addIndividualMatch(id, individualMatch));
    }

    @PutMapping("/{matchId}/setScore/{individualMatchId}")
    public MatchResponse setScores(@PathVariable MatchId matchId, @PathVariable IndividualMatchId individualMatchId, @Valid @RequestBody SetScoresRequest request) {
        return MatchResponse.from(setScoresUseCase.setScores(new SetScoresUseCase.SetScoresCommand(matchId, individualMatchId, request.setScores.stream().map(SetScore::parse).toList())));
    }

    @PutMapping("/{id}/cancel")
    public MatchResponse cancel(@PathVariable MatchId id) {
        return MatchResponse.from(cancelMatchUseCase.cancelMatch(id));
    }

    @PutMapping("/{id}/walkover/{matchResult}")
    public MatchResponse walkover(@PathVariable MatchId id, @Valid @PathVariable MatchResult matchResult) {
        return MatchResponse.from(walkoverMatchUseCase.walkoverMatch(id, matchResult));
    }

    /**
     * confirm the final result of a decided match (also walkovers), publishes a MatchResultConfirmedEvent
     */
    @PutMapping("/{id}/confirm")
    public MatchResponse confirm(@PathVariable MatchId id) {
        return MatchResponse.from(confirmMatchResultUseCase.confirmResult(id));
    }

    @GetMapping("/{id}/result")
    public ResultResponse getResult(@PathVariable MatchId id) {
        //TODO implement this and redo the response format
        return new ResultResponse(0, 0, MatchResult.DRAW, List.of(), List.of(), "", "");
    }


    //TODO temporary
    @GetMapping("/{id}/report-data")
    public ReportDataResponse getReportData(@PathVariable MatchId id) {
        return ReportDataResponse.from(getReportDataUseCase.getReportData(id));
    }
    public record ResultResponse(int wins, int losses, MatchResult matchResult, List<String> ourPlayers, List<String> opponentPlayers, String ourTeam, String opponentTeam ){}
    //public record IndividualMatchResultResponse(int )
    //TODO temporary
    public record ReportDataResponse(UUID matchId, String team, String opponent,
                                     int ownGames, int opponentGames, List<String> highlights) {
        public static ReportDataResponse from(GetReportDataUseCase.ReportData reportData){
            return new ReportDataResponse(reportData.matchId().matchId(), reportData.team(), reportData.opponent().name(), reportData.ownGames(), reportData.opponentGames(), reportData.highlights());
        }
    }

    //create Match Message
    public record CreateMatchRequest(
            @NotBlank String opponent,
            @NotNull UUID teamId,
            @NotNull @Pattern(regexp = "HOME|AWAY", message = "{match.error.wrongvenue}") String venue,
            //Look at Venue domain layer enum
            List<AddIndividualMatchRequest> matches,
            @NotNull @Pattern(regexp = "FOUR_PLAYER|SIX_PLAYER", message = "{match.error.wrongformat}") String format) {
    }

    //Create Individual Match Message
    public record AddIndividualMatchRequest(
            @NotNull @Pattern(regexp = "SINGLE|DOUBLE", message = "{match.error.wrongtype}") String type,
            @NotNull List<UUID> ownPlayers,
            List<String> OpponentPlayers,
            List<String> setScores) {
    }

    public record MatchResponse(UUID id, String MatchStatus, String opponent, UUID teamId, String venue,
                                List<IndividualMatchResponse> matches, String matchResult) {
        public static MatchResponse from(Match match) {
            return new MatchResponse(match.getId().matchId(), match.getStatus().toString(), match.getOpponentTeam().name(), match.getTeam().teamId(), match.getVenue().toString(), match.getMatches().stream().map(IndividualMatchResponse::from).toList(), match.didOurTeamWin().toString());
        }

    }

    //update Match Message
    public record UpdateMatchRequest(
            @Size(min = 1) String opponent,
            UUID teamId,
            @Pattern(regexp = "HOME|AWAY", message = "{match.error.wrongvenue}") String venue,
            //Look at Venue domain layer enum
            List<UpdateIndividualMatchRequest> matches,
            @Pattern(regexp = "WALKOVER|CANCELLED", message = "{match.error.wrongstatus}") String matchStatus,
            @Pattern(regexp = "OWN_WIN|OPPONENT_WIN", message = "{match.error.wrongresult}") String matchResult) {
    }

    //update Individual Match Message
    public record UpdateIndividualMatchRequest(
            @NotNull UUID id,
            short slot,
            @Pattern(regexp = "SINGLE|DOUBLE", message = "{match.error.wrongtype}") String type,
            List<UUID> ownPlayers,
            List<String> opponentPlayers,
            List<String> setScores) {
        public UpdateIndividualMatchUseCase.UpdateIndividualMatchCommand to() {
            return new UpdateIndividualMatchUseCase.UpdateIndividualMatchCommand(id != null ? new IndividualMatchId(id) : null, slot, type, ownPlayers.stream().map(Player::new).toList(), opponentPlayers.stream().map(OpponentPlayer::new).toList(), setScores.stream().map(SetScore::parse).toList());
        }
    }

    public record SetScoresRequest(@Size(min = 1) List<String> setScores) {
    }

    public record IndividualMatchResponse(UUID id, int slot, List<UUID> playerIds, List<String> opponents,
                                          List<String> scores) {
        public static IndividualMatchResponse from(IndividualMatch individualMatch) {
            return new IndividualMatchResponse(individualMatch.getId().individualMatchId(), individualMatch.getSlot(), individualMatch.getOwnPlayers().stream().map(Player::playerId).toList(), individualMatch.getOpponentPlayers().stream().map(OpponentPlayer::name).toList(), individualMatch.getSetScores().stream().map(SetScore::toString).toList());
        }

    }
}