package de.rwth.matchday.ranking.port.in;

import de.rwth.matchday.ranking.common.Validation;
import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.ranking.GameType;
import de.rwth.matchday.ranking.domain.model.ranking.TeamPlayerRanking;
import de.rwth.matchday.ranking.domain.model.standing.MatchOutcome;
import de.rwth.matchday.ranking.domain.model.team.PlayerId;
import de.rwth.matchday.ranking.domain.model.team.TeamId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

/**
 * Use case "Update ranking": a confirmed match result updates the internal player ranking of the own team
 * (and, if season and result are given, the club-team standings).
 */
public interface RecordMatchResultUseCase {

    /**
     * Syntactic validation only - set scores, players per game and the result are checked by the domain.
     *
     * @param season optional, together with result it updates the standings
     * @param result optional, requires a season
     */
    record RecordMatchResultCommand(@NotNull MatchId matchId,
                                    @NotNull TeamId teamId,
                                    String season,
                                    MatchOutcome result,
                                    @NotNull List<@NotNull @Valid GameResult> games) {

        public RecordMatchResultCommand(MatchId matchId, TeamId teamId, String season, MatchOutcome result, List<GameResult> games) {
            this.matchId = matchId;
            this.teamId = teamId;
            this.season = season;
            this.result = result;
            this.games = games;
            Validation.validate(this);
        }
    }

    /**
     * one individual game of the match
     *
     * @param slot       position of the game in the match (1..n), optional
     * @param ownPlayers 1 for a single, 2 for a double
     * @param setScores  "own:opponent" per set, e.g. "11:8"
     */
    record GameResult(@Positive Integer slot,
                      @NotNull GameType type,
                      @NotNull List<@NotNull PlayerId> ownPlayers,
                      @NotNull List<@NotNull String> setScores) {
    }

    /**
     * Idempotent: the same result again changes nothing, a corrected result for the same match replaces the old one.
     * PlayerRankingUpdated is published only if the ranking changed.
     */
    TeamPlayerRanking recordMatchResult(RecordMatchResultCommand command);
}
