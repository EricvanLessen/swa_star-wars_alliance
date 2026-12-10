package de.rwth.matchday.llm.adapter.in.messaging;

import de.rwth.matchday.llm.adapter.in.LineupAdviceMessages.AdviceRequestBody;
import de.rwth.matchday.llm.adapter.in.LineupAdviceMessages.AdviceResponseBody;
import de.rwth.matchday.llm.common.Message;
import de.rwth.matchday.llm.port.in.RecommendLineupUseCase;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

/**
 * c) messaging (request-reply over Kafka): RecommendLineupCommand in, LineupRecommendedEvent or
 * LineupRecommendationFailedEvent out. The reply carries the correlationid of the command and uses it as key.
 * Receiving and replying stay in this adapter - like an HTTP controller returning its response.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "messaging.kafka.enabled", havingValue = "true")
public class LineupAdviceKafkaListener {
    static final String REQUEST_TYPE = "RecommendLineupCommand";
    static final String ANSWER_TYPE = "LineupRecommendedEvent";
    static final String FAILURE_TYPE = "LineupRecommendationFailedEvent";
    private final RecommendLineupUseCase recommendLineupUseCase;
    private final KafkaTemplate<UUID, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String replyTopic;

    public LineupAdviceKafkaListener(RecommendLineupUseCase recommendLineupUseCase, KafkaTemplate<UUID, String> kafkaTemplate,
                                     ObjectMapper objectMapper, @Value("${messaging.topic.advice-replies}") String replyTopic) {
        this.recommendLineupUseCase = recommendLineupUseCase;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.replyTopic = replyTopic;
    }

    @KafkaListener(id = "llm-advice-requests", topics = "${messaging.topic.advice-requests}")
    public void messageReceived(String messageJson, @Header("type") String messageType) {
        if (!REQUEST_TYPE.equals(messageType)) {
            return;
        }
        Message<AdviceRequestBody> request;
        try {
            request = objectMapper.readValue(messageJson, new TypeReference<>() {
            });
        } catch (Exception e) {
            // a broken message must not block the partition - log and skip
            log.error("Could not read {} message: {}", messageType, e.getMessage());
            return;
        }
        if (request.getCorrelationid() == null || request.getData() == null) {
            log.error("{} without correlationid or data skipped", messageType);
            return;
        }
        try {
            Object answer = AdviceResponseBody.from(recommendLineupUseCase.recommend(request.getData().toCommand()));
            reply(request, ANSWER_TYPE, answer);
        } catch (RuntimeException e) {
            log.warn("Recommendation {} failed: {}", request.getCorrelationid(), e.getMessage());
            reply(request, FAILURE_TYPE, Map.of("status", "FAILED", "error", String.valueOf(e.getMessage())));
        }
    }

    private void reply(Message<?> request, String type, Object payload) {
        Message<Object> message = new Message<>(type, payload);
        message.setCorrelationid(request.getCorrelationid());
        message.setTraceid(request.getTraceid());
        try {
            ProducerRecord<UUID, String> record = new ProducerRecord<>(replyTopic,
                    UUID.fromString(request.getCorrelationid()), objectMapper.writeValueAsString(message));
            record.headers().add("type", type.getBytes(StandardCharsets.UTF_8));
            kafkaTemplate.send(record).whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Reply {} for {} could not be sent: {}", type, request.getCorrelationid(), ex.getMessage());
                }
            });
        } catch (Exception e) {
            log.error("Reply {} for {} could not be sent: {}", type, request.getCorrelationid(), e.getMessage());
        }
    }
}
