package de.rwth.matchday.lineup.port.in;

import de.rwth.matchday.common.messages.Validation;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRanking;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Use case 1 "check the planned lineups after a match result": the result of a played match updated the internal
 * ranking, the AI service checks whether a position in the planned lineups of the team should change.
 * Triggered by the PlayerRankingUpdatedEvent of the ranking context (choreography).
 */
public interface CheckLineupsAfterRankingUpdateUseCase {

    /**
     * @param ranking the updated ranking as carried by the event (event-carried state transfer, no call back to ranking-service)
     */
    record RankingUpdatedCommand(@NotNull TeamId teamId, @NotNull MatchId playedMatchId, @NotNull PlayerRanking ranking) {

        public RankingUpdatedCommand(TeamId teamId, MatchId playedMatchId, PlayerRanking ranking) {
            this.teamId = teamId;
            this.playedMatchId = playedMatchId;
            this.ranking = ranking;
            Validation.validate(this);
        }
    }

    /**
     * Checks every open (PROPOSED or REVIEWED) lineup of the team except the one of the played match.
     *
     * @return the started checks, empty if the team has no planned lineup
     */
    List<LineupRecommendation> checkOpenLineups(RankingUpdatedCommand command);
}
