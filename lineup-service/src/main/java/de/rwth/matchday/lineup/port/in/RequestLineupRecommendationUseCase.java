package de.rwth.matchday.lineup.port.in;

import de.rwth.matchday.common.messages.Validation;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public interface RequestLineupRecommendationUseCase {

    record RequestLineupRecommendationCommand(@NotNull MatchId matchId, @NotNull TeamId teamId, UUID scheduleId) {

        public RequestLineupRecommendationCommand(MatchId matchId, TeamId teamId) {
            this(matchId, teamId, null);
        }

        public RequestLineupRecommendationCommand(MatchId matchId, TeamId teamId, UUID scheduleId) {
            this.matchId = matchId;
            this.teamId = teamId;
            this.scheduleId = scheduleId;
            Validation.validate(this);
        }
    }

    /**
     * @return COMPLETED if the AI service answered synchronously (or the fallback was used), PENDING otherwise
     */
    LineupRecommendation request(RequestLineupRecommendationCommand command);
}
