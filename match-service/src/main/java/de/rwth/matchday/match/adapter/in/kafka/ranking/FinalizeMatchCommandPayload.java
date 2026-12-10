package de.rwth.matchday.match.adapter.in.kafka.ranking;

import de.rwth.matchday.match.port.in.FinalizeMatchUseCase;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.List;
import java.util.UUID;

public record FinalizeMatchCommandPayload(
        @NotNull UUID id,
        String opponent,
        UUID teamId,
        @Pattern(regexp = "HOME|AWAY", message = "{match.error.wrongvenue}") String venue,
        @Pattern(regexp = "FOUR_PLAYER|SIX_PLAYER", message = "{match.error.wrongformat}") String format,
        @Pattern(regexp = "WALKOVER|CANCELLED", message = "{match.error.wrongstatus}") String status,
        @Pattern(regexp = "OWN_WIN|OPPONENT_WIN", message = "{match.error.wrongresult}") String result,
        List<FinalizeIndividualMatchCommandPayload> matches)
        {
                public FinalizeMatchUseCase.FinalizeMatchCommand toFinalizeMatchCommand(){
                        return new  FinalizeMatchUseCase.FinalizeMatchCommand(id, opponent, teamId, venue, status, result, format, matches.stream().map( FinalizeIndividualMatchCommandPayload::toFinalizeIndividualMatchCommand).toList());
                }
        }
