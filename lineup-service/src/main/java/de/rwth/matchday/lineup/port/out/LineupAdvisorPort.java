package de.rwth.matchday.lineup.port.out;

import de.rwth.matchday.lineup.domain.model.ranking.PlayerRankingEntry;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupAdvice;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import de.rwth.matchday.lineup.domain.model.team.MatchFormat;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;

import java.util.List;
import java.util.Optional;

/**
 * Port to the AI service. The interaction style (sync HTTP, async HTTP, Kafka) is hidden in the adapter:
 * a synchronous adapter returns the advice, an asynchronous adapter returns empty and the answer arrives later
 * through {@link de.rwth.matchday.lineup.port.in.CompleteLineupRecommendationUseCase}.
 */
public interface LineupAdvisorPort {

    /**
     * @param ranking null if the player has no counted game in the internal ranking (or the ranking is unknown)
     */
    record Candidate(PlayerId playerId, String name, PlayerRankingEntry ranking) {
    }

    /**
     * @param plannedSingles the singles of the planned lineup that is checked, empty for a new suggestion
     */
    record AdviceRequest(RecommendationId recommendationId, MatchFormat format, List<Candidate> candidates,
                         List<PlayerId> plannedSingles) {

        public AdviceRequest {
            plannedSingles = plannedSingles == null ? List.of() : List.copyOf(plannedSingles);
        }
    }

    class AdvisorUnavailableException extends RuntimeException {
        public AdvisorUnavailableException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * @throws AdvisorUnavailableException if the request could not be handed over to the AI service
     */
    Optional<LineupAdvice> requestAdvice(AdviceRequest request);
}
