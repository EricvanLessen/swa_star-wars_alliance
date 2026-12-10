package de.rwth.matchday.match.adapter.out.persistence.mongodb;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Document(collection = "matches")
public record MatchDocument(
        @Id
        UUID id,
        String status,
        String opponentTeam,
        UUID team,
        String venue,
        List<IndividualMatchDocument> matches,
        String matchFormat,
        String matchResult) {

}
