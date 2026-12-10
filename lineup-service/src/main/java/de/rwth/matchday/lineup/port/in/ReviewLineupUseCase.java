package de.rwth.matchday.lineup.port.in;

import de.rwth.matchday.common.messages.Validation;
import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import jakarta.validation.constraints.NotNull;

public interface ReviewLineupUseCase {

    record ReviewLineupCommand(@NotNull LineupId lineupId, @NotNull PlayerId reviewedBy) {

        public ReviewLineupCommand(LineupId lineupId, PlayerId reviewedBy) {
            this.lineupId = lineupId;
            this.reviewedBy = reviewedBy;
            Validation.validate(this);
        }
    }

    Lineup review(ReviewLineupCommand command);
}
