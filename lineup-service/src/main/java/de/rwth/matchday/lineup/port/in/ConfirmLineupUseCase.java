package de.rwth.matchday.lineup.port.in;

import de.rwth.matchday.common.messages.Validation;
import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import jakarta.validation.constraints.NotNull;

public interface ConfirmLineupUseCase {

    record ConfirmLineupCommand(@NotNull LineupId lineupId, @NotNull PlayerId confirmedBy) {

        public ConfirmLineupCommand(LineupId lineupId, PlayerId confirmedBy) {
            this.lineupId = lineupId;
            this.confirmedBy = confirmedBy;
            Validation.validate(this);
        }
    }

    Lineup confirm(ConfirmLineupCommand command);
}
