package de.rwth.matchday.match.adapter.out.kafka;

import de.rwth.matchday.match.domain.model.match.Match;

import java.time.LocalDate;
import java.util.UUID;

public record MatchCreatedEventPayload(
        String opponent,
        UUID teamId
) {
    public static MatchCreatedEventPayload from(Match match) {
        return  new MatchCreatedEventPayload( match.getOpponentTeam().name(), match.getTeam().teamId());
    }
}
