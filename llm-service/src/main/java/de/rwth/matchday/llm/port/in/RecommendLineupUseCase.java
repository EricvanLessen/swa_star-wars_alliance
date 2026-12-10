package de.rwth.matchday.llm.port.in;

import de.rwth.matchday.llm.common.Validation;
import de.rwth.matchday.llm.domain.model.advice.Candidate;
import de.rwth.matchday.llm.domain.model.advice.LineupAdvice;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;
import java.util.UUID;

/**
 * Ranks the candidates of a lineup (strongest first) or checks a planned singles order. Same use case for all three interaction styles
 * (synchronous HTTP, HTTP job, Kafka) - only the driving adapters differ.
 */
public interface RecommendLineupUseCase {

    /**
     * @param plannedSingles optional: singles order of a planned lineup that should be checked (use cases 1 and 2)
     */
    record RecommendLineupCommand(@NotBlank String matchFormat, @Positive int playersNeeded,
                                  @NotEmpty List<@NotNull Candidate> candidates, List<UUID> plannedSingles) {

        public RecommendLineupCommand(String matchFormat, int playersNeeded, List<Candidate> candidates, List<UUID> plannedSingles) {
            this.matchFormat = matchFormat;
            this.playersNeeded = playersNeeded;
            this.candidates = candidates;
            this.plannedSingles = plannedSingles == null ? List.of() : plannedSingles;
            Validation.validate(this);
        }

        public RecommendLineupCommand(String matchFormat, int playersNeeded, List<Candidate> candidates) {
            this(matchFormat, playersNeeded, candidates, List.of());
        }
    }

    LineupAdvice recommend(RecommendLineupCommand command);
}
