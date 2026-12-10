package de.rwth.matchday.llm.domain.model.advice;

import java.util.List;
import java.util.UUID;

/**
 * Value Object: player ids ordered from strongest to weakest, plus the model's explanation.
 */
public record LineupAdvice(List<UUID> ranking, String rationale) {

    public LineupAdvice {
        ranking = List.copyOf(ranking);
    }
}
