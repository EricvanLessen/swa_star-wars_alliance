package de.rwth.matchday.lineup.adapter.out.llm;

import de.rwth.matchday.lineup.common.RestClients;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupAdvice;
import de.rwth.matchday.lineup.port.out.LineupAdvisorPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.time.Duration;
import java.util.Optional;

/**
 * b) asynchronous HTTP: POST /llm/lineup-recommendation-jobs answers 202 Accepted + Location,
 * the result is polled by {@link de.rwth.matchday.lineup.adapter.in.llm.LlmAdviceJobPoller}.
 */
@Component
@ConditionalOnProperty(name = "lineup.advisor.mode", havingValue = "async-http")
public class LlmAsyncHttpAdvisor implements LineupAdvisorPort {
    private final RestClient client;
    private final PendingAdviceJobs pendingAdviceJobs;

    public LlmAsyncHttpAdvisor(@Value("${llm.service.url}") String url,
                               @Value("${http.client.connect-timeout:2s}") Duration connectTimeout,
                               @Value("${http.client.read-timeout:10s}") Duration readTimeout,
                               PendingAdviceJobs pendingAdviceJobs) {
        this.client = RestClients.create(url, connectTimeout, readTimeout);
        this.pendingAdviceJobs = pendingAdviceJobs;
    }

    @Override
    public Optional<LineupAdvice> requestAdvice(AdviceRequest request) {
        try {
            ResponseEntity<LlmAdviceMessages.AdviceJobBody> response = client.post().uri("/llm/lineup-recommendation-jobs")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(LlmAdviceMessages.AdviceRequestBody.from(request))
                    .retrieve()
                    .toEntity(LlmAdviceMessages.AdviceJobBody.class);
            URI location = response.getHeaders().getLocation();
            if (location == null) {
                throw new AdvisorUnavailableException("llm-service returned no Location header", null);
            }
            pendingAdviceJobs.add(request.recommendationId(), location);
            return Optional.empty();
        } catch (RestClientException e) {
            throw new AdvisorUnavailableException("llm-service: " + e.getMessage(), e);
        }
    }
}
