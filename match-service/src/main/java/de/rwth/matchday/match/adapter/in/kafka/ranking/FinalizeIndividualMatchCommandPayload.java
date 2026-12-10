package de.rwth.matchday.match.adapter.in.kafka.ranking;

import de.rwth.matchday.common.messages.Validation;
import de.rwth.matchday.match.domain.model.individualmatch.SetScore;
import de.rwth.matchday.match.port.in.FinalizeMatchUseCase;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.List;
import java.util.UUID;

public record FinalizeIndividualMatchCommandPayload (
        UUID individualMatchId,
        Short slot,
        @Pattern(regexp = "SINGLE|DOUBLE", message = "{match.error.wrongtype}") String type,
        List<UUID> ownPlayers,
        List<String> opponents,
        List<SetScore> scores
){
    public FinalizeIndividualMatchCommandPayload(UUID individualMatchId, Short slot, String type, List<UUID> ownPlayers,  List<String> opponents, List<SetScore> scores){
        this.individualMatchId = individualMatchId;
        this.slot = slot;
        this.type = type;
        this.ownPlayers = ownPlayers;
        this.opponents = opponents;
        this.scores = scores;
        Validation.validate(this);
    }
    public FinalizeMatchUseCase.FinalizeIndividualMatchCommand toFinalizeIndividualMatchCommand(){
        return new  FinalizeMatchUseCase.FinalizeIndividualMatchCommand(individualMatchId, slot, type, ownPlayers, opponents, scores);
    }
}
