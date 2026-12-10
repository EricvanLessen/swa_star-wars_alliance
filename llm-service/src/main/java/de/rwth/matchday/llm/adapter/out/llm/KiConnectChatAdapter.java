package de.rwth.matchday.llm.adapter.out.llm;

import de.rwth.matchday.llm.application.exception.ExternalServiceUnavailableException;
import de.rwth.matchday.llm.common.RestClients;
import de.rwth.matchday.llm.domain.model.exception.InvalidModelAnswerException;
import de.rwth.matchday.llm.port.out.LanguageModelPort;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * KI:connect.nrw offers an OpenAI compatible chat-completions endpoint.
 * API key and model name come only from configuration (environment variables, never committed).
 */
@Component
@ConditionalOnProperty(name = "llm.provider", havingValue = "kiconnect")
public class KiConnectChatAdapter implements LanguageModelPort {
    private final RestClient client;
    private final String model;

    public KiConnectChatAdapter(@Value("${ki.connect.base-url}") String baseUrl,
                                @Value("${ki.connect.api-key}") String apiKey,
                                @Value("${ki.connect.model}") String model,
                                @Value("${ki.connect.read-timeout:30s}") Duration readTimeout) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("KI_CONNECT_API_KEY is required for llm.provider=kiconnect");
        }
        if (model == null || model.isBlank()) {
            throw new IllegalStateException("KI_CONNECT_MODEL must name a model that is enabled for the API");
        }
        this.client = RestClients.create(baseUrl, Duration.ofSeconds(2), readTimeout).mutate()
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .build();
        this.model = model;
    }

    @Override
    public String complete(String systemPrompt, String userPrompt) {
        Map<String, Object> body = Map.of("model", model, "messages", List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userPrompt)));
        JsonNode response;
        try {
            response = client.post().uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException e) {
            throw new ExternalServiceUnavailableException("KI:connect", e);
        }
        String text = response == null ? "" : response.path("choices").path(0).path("message").path("content").asText("");
        if (text.isBlank()) {
            throw new InvalidModelAnswerException("KI:connect hat keine Antwort geliefert.");
        }
        return text;
    }
}
