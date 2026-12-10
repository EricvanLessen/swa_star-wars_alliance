package de.rwth.matchday.match.adapter.in.kafka.lineup;

import de.rwth.matchday.common.messages.Validation;
import de.rwth.matchday.match.domain.model.match.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.List;
import java.util.UUID;

public record CreateMatchCommandPayload(
        @NotNull UUID id,
        @NotBlank
        String opponent,
        @NotNull
        UUID teamId,
        @NotNull @Pattern(regexp = "HOME|AWAY", message = "{match.error.wrongvenue}") String venue,
        @Pattern(regexp = "FOUR_PLAYER|SIX_PLAYER", message = "{match.error.wrongformat}") String format,
        List<CreateIndividualMatchCommandPayload> individualmatches) {
    public CreateMatchCommandPayload(UUID id, String opponent, UUID teamId, String venue, String format, List<CreateIndividualMatchCommandPayload> individualmatches) {
        this.id = id;
        this.opponent = opponent;
        this.teamId = teamId;
        this.venue = venue;
        this.format = format;
        this.individualmatches = individualmatches;
        Validation.validate(this);
    }

    public Match toMatch() {
        //allow null values for individualmatches ... we dont particularly need them yet
        if (individualmatches == null) {
            return new Match(new MatchId(id), new OpponentTeam(opponent), new Team(teamId), Venue.valueOf(venue), MatchFormat.valueOf(format));
        }
        return new Match(new MatchId(id), new OpponentTeam(opponent), new Team(teamId), Venue.valueOf(venue), individualmatches.stream().map(CreateIndividualMatchCommandPayload::toIndividualMatch).toList(), MatchFormat.valueOf(format));
    }
}
