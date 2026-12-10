package de.rwth.matchday.llm.adapter.in;

import de.rwth.matchday.llm.domain.model.advice.Candidate;
import de.rwth.matchday.llm.domain.model.advice.CandidateRanking;
import de.rwth.matchday.llm.domain.model.advice.LineupAdvice;
import de.rwth.matchday.llm.port.in.RecommendLineupUseCase.RecommendLineupCommand;

import java.util.List;
import java.util.UUID;

/**
 * JSON contract with lineup-service - the same bodies for synchronous HTTP, HTTP jobs and Kafka messages
 * (counterpart: LlmAdviceMessages in lineup-service).
 */
public final class LineupAdviceMessages {

    private LineupAdviceMessages() {
    }

    /**
     * rank and Bilanz are optional (internal ranking of ranking-service), all four counts are needed to use them
     */
    public record CandidateBody(UUID playerId, String name, Integer rank, Integer singlesWins, Integer singlesLosses,
                                Integer doublesWins, Integer doublesLosses) {

        public CandidateBody(UUID playerId, String name) {
            this(playerId, name, null, null, null, null, null);
        }

        Candidate toCandidate() {
            boolean ranked = rank != null && singlesWins != null && singlesLosses != null && doublesWins != null && doublesLosses != null;
            return new Candidate(playerId, name, ranked ? new CandidateRanking(rank, singlesWins, singlesLosses, doublesWins, doublesLosses) : null);
        }
    }

    /**
     * @param plannedSingles optional: the planned singles order that should be checked (position 1 first)
     */
    public record AdviceRequestBody(String matchFormat, int playersNeeded, List<CandidateBody> candidates,
                                    List<UUID> plannedSingles) {

        public AdviceRequestBody(String matchFormat, int playersNeeded, List<CandidateBody> candidates) {
            this(matchFormat, playersNeeded, candidates, null);
        }

        public RecommendLineupCommand toCommand() {
            List<Candidate> mapped = candidates == null ? null : candidates.stream()
                    .map(candidate -> candidate == null ? null : candidate.toCandidate())
                    .toList();
            return new RecommendLineupCommand(matchFormat, playersNeeded, mapped, plannedSingles);
        }
    }

    public record AdviceResponseBody(List<String> ranking, String rationale) {

        public static AdviceResponseBody from(LineupAdvice advice) {
            return new AdviceResponseBody(advice.ranking().stream().map(UUID::toString).toList(), advice.rationale());
        }
    }
}
