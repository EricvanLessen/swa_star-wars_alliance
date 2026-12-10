package de.rwth.matchday.ranking.adapter.in.match;

import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.ranking.GameType;
import de.rwth.matchday.ranking.domain.model.standing.MatchOutcome;
import de.rwth.matchday.ranking.domain.model.team.PlayerId;
import de.rwth.matchday.ranking.domain.model.team.TeamId;
import de.rwth.matchday.ranking.port.in.RecordMatchResultUseCase.GameResult;
import de.rwth.matchday.ranking.port.in.RecordMatchResultUseCase.RecordMatchResultCommand;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.UUID;

/**
 * Published language of match-service (data of MatchResultConfirmedEvent / FinalMatchResultChangedEvent),
 * only the fields ranking needs. Other fields (opponent, date, format, opponentPlayers, ...) are ignored.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MatchResultConfirmedPayload(UUID matchId, UUID teamId, String season, MatchOutcome result,
                                          List<IndividualMatch> individualMatches) {

    public static final String DEFAULT_SEASON = "2026/27";

    /**
     * @param setScores "own:opponent" per set, e.g. "11:8"
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IndividualMatch(Integer slot, GameType type, List<UUID> ownPlayers, List<String> setScores) {
    }

    RecordMatchResultCommand toCommand() {
        String resolvedSeason = (season == null || season.isBlank()) ? DEFAULT_SEASON : season;
        return new RecordMatchResultCommand(
                matchId == null ? null : new MatchId(matchId),
                teamId == null ? null : new TeamId(teamId),
                resolvedSeason,
                result,
                individualMatches == null ? null : individualMatches.stream().map(MatchResultConfirmedPayload::toGameResult).toList());
    }

    private static GameResult toGameResult(IndividualMatch game) {
        return new GameResult(game.slot(), game.type(),
                game.ownPlayers() == null ? null : game.ownPlayers().stream().map(id -> id == null ? null : new PlayerId(id)).toList(),
                game.setScores());
    }
}