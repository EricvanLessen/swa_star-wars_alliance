package de.rwth.matchday.lineup.port.in;
import de.rwth.matchday.common.messages.Validation;
import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.lineup.RejectionReason;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import jakarta.validation.constraints.NotNull;

public interface RejectLineupUseCase {

    record RejectLineupCommand(@NotNull LineupId lineupId, @NotNull PlayerId rejectedBy, @NotNull RejectionReason reason) {

        public RejectLineupCommand(LineupId lineupId, PlayerId rejectedBy, RejectionReason reason) {
            this.lineupId = lineupId;
            this.rejectedBy = rejectedBy;
            this.reason = reason;
            Validation.validate(this);
        }
    }

    Lineup reject(RejectLineupCommand command);
}
