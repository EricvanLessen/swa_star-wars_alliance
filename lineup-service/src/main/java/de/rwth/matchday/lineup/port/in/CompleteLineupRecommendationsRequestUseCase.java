package de.rwth.matchday.lineup.port.in;

import de.rwth.matchday.common.messages.Validation;
import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRanking;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.team.Squad;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public interface CompleteLineupRecommendationsRequestUseCase {
    record CompleteLineupRecommendationRequestCommand(@NotNull MatchId matchId, @NotNull Squad squad, @NotNull Availability availability, @NotNull
                                                      PlayerRanking playerRanking) {

        public CompleteLineupRecommendationRequestCommand(MatchId matchId, Squad squad, Availability availability, PlayerRanking playerRanking) {
            this.matchId = matchId;
            this.squad = squad;
            this.availability = availability;
            this.playerRanking = playerRanking;
            Validation.validate(this);
        }
    }
    public LineupRecommendation request(CompleteLineupRecommendationRequestCommand command);
}
