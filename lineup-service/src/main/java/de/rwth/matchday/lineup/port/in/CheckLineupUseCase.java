package de.rwth.matchday.lineup.port.in;

import de.rwth.matchday.common.messages.Validation;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import jakarta.validation.constraints.NotNull;

/**
 * Use case 2 "check the planned lineup before the match": the captain asks the AI service whether the planned
 * lineup is good, based on the current internal ranking. The AI service may suggest a better one.
 */
public interface CheckLineupUseCase {

    record CheckLineupCommand(@NotNull LineupId lineupId, @NotNull PlayerId requestedBy) {

        public CheckLineupCommand(LineupId lineupId, PlayerId requestedBy) {
            this.lineupId = lineupId;
            this.requestedBy = requestedBy;
            Validation.validate(this);
        }
    }

    /**
     * @return COMPLETED (with a verdict) if the AI service answered synchronously or the fallback was used, PENDING otherwise
     */
    LineupRecommendation check(CheckLineupCommand command);
}
