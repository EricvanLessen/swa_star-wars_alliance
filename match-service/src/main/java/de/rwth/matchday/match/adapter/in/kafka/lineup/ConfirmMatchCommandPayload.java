package de.rwth.matchday.match.adapter.in.kafka.lineup;

import de.rwth.matchday.common.messages.Validation;
import de.rwth.matchday.match.domain.model.match.MatchId;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ConfirmMatchCommandPayload(@NotNull UUID id) {
    public ConfirmMatchCommandPayload(UUID id) {
        this.id = id;
        Validation.validate(this);
    }
    public MatchId toMatchId() {
        return new MatchId(id);
    }
}
