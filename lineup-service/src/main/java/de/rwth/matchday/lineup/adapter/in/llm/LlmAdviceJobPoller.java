package de.rwth.matchday.lineup.adapter.in.llm;

import de.rwth.matchday.lineup.adapter.out.llm.LlmAdviceMessages;
import de.rwth.matchday.lineup.adapter.out.llm.PendingAdviceJobs;
import de.rwth.matchday.lineup.common.RestClients;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import de.rwth.matchday.lineup.port.in.CompleteLineupRecommendationUseCase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.time.Duration;
import java.util.Map;

/**
 * b) asynchronous HTTP, driving side: polls the jobs of llm-service and completes the recommendations.
 * Unreachable llm-service: the job stays pending until the recommendation timeout uses the fallback.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "lineup.advisor.mode", havingValue = "async-http")
public class LlmAdviceJobPoller {
    private final PendingAdviceJobs pendingAdviceJobs;
    private final CompleteLineupRecommendationUseCase completeLineupRecommendationUseCase;
    private final RestClient client;

    public LlmAdviceJobPoller(PendingAdviceJobs pendingAdviceJobs,
                              CompleteLineupRecommendationUseCase completeLineupRecommendationUseCase,
                              @Value("${llm.service.url}") String url,
                              @Value("${http.client.connect-timeout:2s}") Duration connectTimeout,
                              @Value("${http.client.read-timeout:10s}") Duration readTimeout) {
        this.pendingAdviceJobs = pendingAdviceJobs;
        this.completeLineupRecommendationUseCase = completeLineupRecommendationUseCase;
        this.client = RestClients.create(url, connectTimeout, readTimeout);
    }

    @Scheduled(fixedDelayString = "${lineup.advisor.async-http.poll-interval-ms:1000}")
    public void poll() {
        for (Map.Entry<RecommendationId, URI> job : pendingAdviceJobs.snapshot().entrySet()) {
            poll(job.getKey(), job.getValue());
        }
    }

    void poll(RecommendationId recommendationId, URI jobLocation) {
        LlmAdviceMessages.AdviceJobBody job;
        try {
            job = client.get().uri(jobLocation.getPath()).retrieve().body(LlmAdviceMessages.AdviceJobBody.class);
        } catch (HttpClientErrorException.NotFound e) {
            // llm-service lost the job (e.g. restart - jobs are kept in memory)
            completeLineupRecommendationUseCase.completeWithFallback(recommendationId, "KI-Auftrag unbekannt");
            pendingAdviceJobs.remove(recommendationId);
            return;
        } catch (RestClientException e) {
            log.warn("Polling job {} failed: {}", jobLocation, e.getMessage());
            return;
        }
        if (job == null || "PENDING".equals(job.status())) {
            return;
        }
        if ("DONE".equals(job.status()) && job.result() != null) {
            completeLineupRecommendationUseCase.completeWithAdvice(recommendationId, job.result().toAdvice());
        } else {
            completeLineupRecommendationUseCase.completeWithFallback(recommendationId, "KI-Auftrag fehlgeschlagen: " + job.error());
        }
        pendingAdviceJobs.remove(recommendationId);
    }
}
