package de.rwth.matchday.ranking.adapter.in.web;

import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.ranking.GameType;
import de.rwth.matchday.ranking.domain.model.ranking.RankedPlayer;
import de.rwth.matchday.ranking.domain.model.ranking.TeamPlayerRanking;
import de.rwth.matchday.ranking.domain.model.standing.MatchOutcome;
import de.rwth.matchday.ranking.domain.model.team.PlayerId;
import de.rwth.matchday.ranking.domain.model.team.TeamId;
import de.rwth.matchday.ranking.port.in.GetPlayerRankingQuery;
import de.rwth.matchday.ranking.port.in.RecordMatchResultUseCase;
import de.rwth.matchday.ranking.port.in.RecordMatchResultUseCase.GameResult;
import de.rwth.matchday.ranking.port.in.RecordMatchResultUseCase.RecordMatchResultCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

import static de.rwth.matchday.ranking.adapter.in.web.WebIds.idOrNull;

/**
 * (Incoming) Rest Adapter - internal player ranking ("Bilanz") of a team.
 * PUT is the captain's manual "Update ranking" and an entry point without Kafka; the body has the same format as the
 * data of a MatchResultConfirmedEvent.
 */
@RestController
@RequestMapping("/rankings/teams/{teamId}")
@RequiredArgsConstructor
public class PlayerRankingController {
    private final RecordMatchResultUseCase recordMatchResultUseCase;
    private final GetPlayerRankingQuery getPlayerRankingQuery;

    @GetMapping("/players")
    public PlayerRankingResponse getRanking(@PathVariable UUID teamId) {
        return PlayerRankingResponse.from(getPlayerRankingQuery.getPlayerRanking(new TeamId(teamId)));
    }

    /**
     * idempotent - the same result again changes nothing, another result for the match replaces the old one
     */
    @PutMapping("/results/{matchId}")
    public PlayerRankingResponse recordResult(@PathVariable UUID teamId, @PathVariable UUID matchId,
                                              @RequestBody MatchResultRequest request) {
        if (request.matchId() != null && !request.matchId().equals(matchId)) {
            throw new RequestIdMismatchException("matchId", matchId, request.matchId());
        }
        if (request.teamId() != null && !request.teamId().equals(teamId)) {
            throw new RequestIdMismatchException("teamId", teamId, request.teamId());
        }
        return PlayerRankingResponse.from(recordMatchResultUseCase.recordMatchResult(request.toCommand(new MatchId(matchId), new TeamId(teamId))));
    }

    // matchId/teamId are optional, the path wins; unknown fields (opponent, date, opponentPlayers, ...) are ignored
    public record MatchResultRequest(UUID matchId, UUID teamId, String season, MatchOutcome result,
                                     List<IndividualMatchRequest> individualMatches) {

        RecordMatchResultCommand toCommand(MatchId matchId, TeamId teamId) {
            return new RecordMatchResultCommand(matchId, teamId, season, result,
                    individualMatches == null ? null : individualMatches.stream().map(IndividualMatchRequest::toGameResult).toList());
        }
    }

    public record IndividualMatchRequest(Integer slot, GameType type, List<UUID> ownPlayers, List<String> setScores) {

        GameResult toGameResult() {
            return new GameResult(slot, type,
                    ownPlayers == null ? null : ownPlayers.stream().map(playerId -> idOrNull(playerId, PlayerId::new)).toList(),
                    setScores);
        }
    }

    public record PlayerRankingResponse(UUID teamId, int matchesCounted, List<RankedPlayerResponse> ranking) {

        public static PlayerRankingResponse from(TeamPlayerRanking ranking) {
            return new PlayerRankingResponse(ranking.getTeamId().teamId(), ranking.matchesCounted(),
                    ranking.getRanking().stream().map(RankedPlayerResponse::from).toList());
        }
    }

    public record RankedPlayerResponse(int rank, Integer previousRank, UUID playerId,
                                       int singlesWins, int singlesLosses, int doublesWins, int doublesLosses) {

        static RankedPlayerResponse from(RankedPlayer player) {
            return new RankedPlayerResponse(player.rank(), player.previousRank(), player.playerId().playerId(),
                    player.balance().singlesWins(), player.balance().singlesLosses(),
                    player.balance().doublesWins(), player.balance().doublesLosses());
        }
    }
}
