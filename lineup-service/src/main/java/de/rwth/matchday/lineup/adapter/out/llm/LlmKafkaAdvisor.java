package de.rwth.matchday.lineup.adapter.out.llm;

import de.rwth.matchday.common.messages.kafka.Message;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupAdvice;
import de.rwth.matchday.lineup.port.out.LineupAdvisorPort;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * c) messaging: sends a RecommendLineupCommand to Kafka, the answer arrives on the reply topic
 * ({@link de.rwth.matchday.lineup.adapter.in.llm.LlmAdviceKafkaListener}). correlationid = recommendation id.
 */
@Component
@ConditionalOnProperty(name = "lineup.advisor.mode", havingValue = "kafka")
public class LlmKafkaAdvisor implements LineupAdvisorPort {
    public static final String REQUEST_TYPE = "RecommendLineupCommand";
    private final KafkaTemplate<UUID, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String requestTopic;

    public LlmKafkaAdvisor(KafkaTemplate<UUID, String> kafkaTemplate, ObjectMapper objectMapper,
                           @Value("${messaging.topic.advice-requests}") String requestTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.requestTopic = requestTopic;
    }

    @Override
    public Optional<LineupAdvice> requestAdvice(AdviceRequest request) {
        Message<LlmAdviceMessages.AdviceRequestBody> message = new Message<>(REQUEST_TYPE, LlmAdviceMessages.AdviceRequestBody.from(request));
        message.setCorrelationid(request.recommendationId().recommendationId());
        try {
            ProducerRecord<UUID, String> record = new ProducerRecord<>(requestTopic,
                    request.recommendationId().recommendationId(), objectMapper.writeValueAsString(message));
            record.headers().add("type", REQUEST_TYPE.getBytes(StandardCharsets.UTF_8));
            // wait until the broker accepted the command - afterwards llm-service may be down without losing it
            kafkaTemplate.send(record).get(10, TimeUnit.SECONDS);
            return Optional.empty();
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("RecommendLineupCommand could not be serialized", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AdvisorUnavailableException("interrupted while sending to Kafka", e);
        } catch (Exception e) {
            throw new AdvisorUnavailableException("Kafka: " + e.getMessage(), e);
        }
    }
}
