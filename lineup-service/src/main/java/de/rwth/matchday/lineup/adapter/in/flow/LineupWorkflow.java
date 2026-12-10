package de.rwth.matchday.lineup.adapter.in.flow;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/**
 * Spring bean used in the BPMN expressions, e.g. ${lineupWorkflow.reviewDeadline}: keeps the configurable
 * durations (ISO-8601, e.g. PT10M) out of the models.
 */
@Component("lineupWorkflow")
@ConditionalOnProperty(name = "operaton.bpm.enabled", havingValue = "true", matchIfMissing = true)
public class LineupWorkflow {
    private final String reviewDeadline;
    private final String recommendationWait;

    public LineupWorkflow(@Value("${lineup.workflow.review-deadline:PT10M}") String reviewDeadline,
                          @Value("${lineup.workflow.recommendation-wait:PT30S}") String recommendationWait) {
        this.reviewDeadline = reviewDeadline;
        this.recommendationWait = recommendationWait;
    }

    public String getReviewDeadline() {
        return reviewDeadline;
    }

    public String getRecommendationWait() {
        return recommendationWait;
    }

    /**
     * collection of the multi-instance activity "check one planned lineup"
     */
    public List<String> split(String commaSeparated) {
        if (commaSeparated == null || commaSeparated.isBlank()) {
            return List.of();
        }
        return Arrays.asList(commaSeparated.split(","));
    }
}
