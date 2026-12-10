package de.rwth.matchday.lineup.domain.model.recommendation;

import de.rwth.matchday.lineup.domain.model.team.PlayerId;

import java.util.List;

/**
 * Value Object - answer of the AI service: a ranking (best player first) and a short explanation.
 * The content is untrusted until {@link LineupRecommendation#completeWithAdvice(LineupAdvice)} has checked it.
 */
public record LineupAdvice(List<PlayerId> ranking, String rationale) {

    public LineupAdvice {
        ranking = ranking == null ? List.of() : List.copyOf(ranking);
    }
}
