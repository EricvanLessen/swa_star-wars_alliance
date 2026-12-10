package de.rwth.matchday.lineup.adapter.in.llm;

import de.rwth.matchday.common.messages.kafka.Message;
import de.rwth.matchday.lineup.adapter.out.llm.LlmAdviceMessages;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import de.rwth.matchday.lineup.port.in.CompleteLineupRecommendationUseCase;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

/**
 * c) messaging, driving side: answers of llm-service (reply topic), correlated by correlationid.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "lineup.advisor.mode", havingValue = "kafka")
public class LlmAdviceKafkaListener {
    static final String ANSWER_TYPE = "LineupRecommendedEvent";
    static final String FAILURE_TYPE = "LineupRecommendationFailedEvent";
    private final CompleteLineupRecommendationUseCase completeLineupRecommendationUseCase;
    private final ObjectMapper objectMapper;

    @KafkaListener(id = "lineup-advice-replies", topics = "${messaging.topic.advice-replies}")
    public void messageReceived(String messageJson, @Header("type") String messageType) {
        try {
            if (ANSWER_TYPE.equals(messageType)) {
                Message<LlmAdviceMessages.AdviceResponseBody> message = objectMapper.readValue(messageJson, new TypeReference<>() {
                });
                completeLineupRecommendationUseCase.completeWithAdvice(new RecommendationId(message.getCorrelationid()), message.getData().toAdvice());
            } else if (FAILURE_TYPE.equals(messageType)) {
                Message<LlmAdviceMessages.AdviceJobBody> message = objectMapper.readValue(messageJson, new TypeReference<>() {
                });
                completeLineupRecommendationUseCase.completeWithFallback(new RecommendationId(message.getCorrelationid()),
                        "KI-Auftrag fehlgeschlagen: " + message.getData().error());
            }
        } catch (Exception e) {
            // a broken message must not block the partition - log and skip
            log.error("Could not process {} message: {}", messageType, e.getMessage());
        }
    }
}
