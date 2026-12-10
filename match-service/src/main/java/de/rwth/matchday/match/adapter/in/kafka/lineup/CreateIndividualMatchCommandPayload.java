package de.rwth.matchday.match.adapter.in.kafka.lineup;


import de.rwth.matchday.common.messages.Validation;
import de.rwth.matchday.match.domain.model.individualmatch.IndividualMatch;
import de.rwth.matchday.match.domain.model.individualmatch.Player;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record CreateIndividualMatchCommandPayload(
        @NotNull List<UUID> ownPlayers) {
    public CreateIndividualMatchCommandPayload( List<UUID> ownPlayers) {
        this.ownPlayers = ownPlayers;
        Validation.validate(this);
    }
    public IndividualMatch toIndividualMatch(){
        return new IndividualMatch(ownPlayers.stream().map(Player::new).toList());
    }
}
