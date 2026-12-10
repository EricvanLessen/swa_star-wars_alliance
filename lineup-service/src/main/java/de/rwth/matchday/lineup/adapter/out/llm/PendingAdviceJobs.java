package de.rwth.matchday.lineup.adapter.out.llm;

import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Jobs submitted to llm-service that are not finished yet (async HTTP).
 * Shared by the submitting (driven) and the polling (driving) adapter - avoids a dependency cycle between them.
 */
@Component
@ConditionalOnProperty(name = "lineup.advisor.mode", havingValue = "async-http")
public class PendingAdviceJobs {
    private final Map<RecommendationId, URI> jobs = new ConcurrentHashMap<>();

    public void add(RecommendationId recommendationId, URI jobLocation) {
        jobs.put(recommendationId, jobLocation);
    }

    public Map<RecommendationId, URI> snapshot() {
        return Map.copyOf(jobs);
    }

    public void remove(RecommendationId recommendationId) {
        jobs.remove(recommendationId);
    }
}
