package de.rwth.matchday.lineup.adapter.out.llm;

import de.rwth.matchday.lineup.common.RestClients;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupAdvice;
import de.rwth.matchday.lineup.port.out.LineupAdvisorPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Optional;

/**
 * a) synchronous HTTP: POST /llm/lineup-recommendations and wait for the answer (read timeout).
 */
@Component
@ConditionalOnProperty(name = "lineup.advisor.mode", havingValue = "sync-http", matchIfMissing = true)
public class LlmSyncHttpAdvisor implements LineupAdvisorPort {
    private final RestClient client;

    public LlmSyncHttpAdvisor(@Value("${llm.service.url}") String url,
                              @Value("${http.client.connect-timeout:2s}") Duration connectTimeout,
                              @Value("${http.client.read-timeout:10s}") Duration readTimeout) {
        this.client = RestClients.create(url, connectTimeout, readTimeout);
    }

    @Override
    public Optional<LineupAdvice> requestAdvice(AdviceRequest request) {
        try {
            LlmAdviceMessages.AdviceResponseBody response = client.post().uri("/llm/lineup-recommendations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(LlmAdviceMessages.AdviceRequestBody.from(request))
                    .retrieve()
                    .body(LlmAdviceMessages.AdviceResponseBody.class);
            if (response == null) {
                throw new AdvisorUnavailableException("llm-service returned no body", null);
            }
            return Optional.of(response.toAdvice());
        } catch (RestClientException e) {
            throw new AdvisorUnavailableException("llm-service: " + e.getMessage(), e);
        }
    }
}
