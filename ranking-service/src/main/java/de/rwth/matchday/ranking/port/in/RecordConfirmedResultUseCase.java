package de.rwth.matchday.ranking.port.in;

import de.rwth.matchday.ranking.common.Validation;
import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.standing.ConfirmedResult;
import de.rwth.matchday.ranking.domain.model.standing.MatchOutcome;
import de.rwth.matchday.ranking.domain.model.team.TeamId;
import jakarta.validation.constraints.NotNull;

/**
 * Records only the team result of a confirmed match for the club-team standings (no player ranking).
 */
public interface RecordConfirmedResultUseCase {

    /**
     * season and result are checked by the domain (ConfirmedResult)
     */
    record RecordConfirmedResultCommand(@NotNull MatchId matchId, @NotNull TeamId teamId, String season, MatchOutcome result) {

        public RecordConfirmedResultCommand(MatchId matchId, TeamId teamId, String season, MatchOutcome result) {
            this.matchId = matchId;
            this.teamId = teamId;
            this.season = season;
            this.result = result;
            Validation.validate(this);
        }
    }

    /**
     * Upsert by match id: the same result twice is counted once, a corrected result replaces the previous one.
     */
    ConfirmedResult recordResult(RecordConfirmedResultCommand command);
}
