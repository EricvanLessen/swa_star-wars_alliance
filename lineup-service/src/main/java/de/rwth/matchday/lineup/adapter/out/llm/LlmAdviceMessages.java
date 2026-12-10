package de.rwth.matchday.lineup.adapter.out.llm;

import com.fasterxml.jackson.annotation.JsonInclude;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRankingEntry;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupAdvice;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.port.out.LineupAdvisorPort;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * JSON contract with llm-service (same body for sync HTTP, async HTTP jobs and Kafka messages).
 */
public final class LlmAdviceMessages {

    private LlmAdviceMessages() {
    }

    /**
     * plannedSingles and the ranking fields of the candidates are optional (omitted if null), older llm-service
     * versions simply ignore them.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AdviceRequestBody(String matchFormat, int playersNeeded, List<CandidateBody> candidates,
                                    List<UUID> plannedSingles) {

        public static AdviceRequestBody from(LineupAdvisorPort.AdviceRequest request) {
            return new AdviceRequestBody(request.format().name(), request.format().playerCount(),
                    request.candidates().stream().map(CandidateBody::from).toList(),
                    request.plannedSingles().isEmpty() ? null : request.plannedSingles().stream().map(PlayerId::playerId).toList());
        }
    }

    /**
     * rank and Bilanz from the internal ranking, null if the player has no counted game
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CandidateBody(UUID playerId, String name, Integer rank, Integer singlesWins, Integer singlesLosses,
                                Integer doublesWins, Integer doublesLosses) {

        static CandidateBody from(LineupAdvisorPort.Candidate candidate) {
            PlayerRankingEntry ranking = candidate.ranking();
            if (ranking == null) {
                return new CandidateBody(candidate.playerId().playerId(), candidate.name(), null, null, null, null, null);
            }
            return new CandidateBody(candidate.playerId().playerId(), candidate.name(), ranking.rank(), ranking.singlesWins(),
                    ranking.singlesLosses(), ranking.doublesWins(), ranking.doublesLosses());
        }
    }

    /**
     * ranking as strings: the answer comes from an LLM, ids that are no UUIDs are dropped and the domain decides
     * whether the remaining ranking is usable.
     */
    public record AdviceResponseBody(List<String> ranking, String rationale) {

        public LineupAdvice toAdvice() {
            List<PlayerId> playerIds = ranking == null ? List.of() : ranking.stream()
                    .map(AdviceResponseBody::parseOrNull)
                    .filter(Objects::nonNull)
                    .map(PlayerId::new)
                    .toList();
            return new LineupAdvice(playerIds, rationale);
        }

        private static UUID parseOrNull(String value) {
            try {
                return UUID.fromString(value);
            } catch (RuntimeException e) {
                return null;
            }
        }
    }

    public record AdviceJobBody(UUID jobId, String status, AdviceResponseBody result, String error) {
    }
}
