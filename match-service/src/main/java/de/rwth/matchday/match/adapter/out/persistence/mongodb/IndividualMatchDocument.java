package de.rwth.matchday.match.adapter.out.persistence.mongodb;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;
import java.util.UUID;

@Document(collection = "matches")
public record IndividualMatchDocument(
        @Id
        UUID id,
        short slot,
        String type,
        List<UUID> ownPlayers,
        List<String> opponentPlayers,
        List<String> setScores
) {

}
