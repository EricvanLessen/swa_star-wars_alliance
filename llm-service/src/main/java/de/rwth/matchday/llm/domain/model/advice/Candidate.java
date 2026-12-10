package de.rwth.matchday.llm.domain.model.advice;

import java.util.UUID;

/**
 * Value Object: a player lineup-service may line up. The name only helps the model, the id is what counts.
 *
 * @param ranking the player's entry in the internal ranking of the team, null if unknown
 */
public record Candidate(UUID playerId, String name, CandidateRanking ranking) {

    public Candidate(UUID playerId, String name) {
        this(playerId, name, null);
    }
}
