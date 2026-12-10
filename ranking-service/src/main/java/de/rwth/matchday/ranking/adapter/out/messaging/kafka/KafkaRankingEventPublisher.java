package de.rwth.matchday.ranking.adapter.out.messaging.kafka;

import de.rwth.matchday.ranking.adapter.out.messaging.EventType;
import de.rwth.matchday.ranking.adapter.out.messaging.PlayerRankingUpdatedEventPayload;
import de.rwth.matchday.ranking.common.Message;
import de.rwth.matchday.ranking.domain.model.ranking.PlayerRankingUpdated;
import de.rwth.matchday.ranking.port.out.PublishRankingEventPort;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * (outgoing) Kafka adapter - publishes ranking events to the topic "ranking".
 * Key = teamId: all updates of one team land in the same partition and keep their order.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "messaging.provider", havingValue = "kafka")
public class KafkaRankingEventPublisher implements PublishRankingEventPort {
    private final KafkaTemplate<UUID, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public KafkaRankingEventPublisher(KafkaTemplate<UUID, String> kafkaTemplate, ObjectMapper objectMapper,
                                      @Value("${messaging.topic.ranking-events}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    @Override
    public void publishPlayerRankingUpdated(PlayerRankingUpdated event) {
        Message<PlayerRankingUpdatedEventPayload> message = new Message<>(EventType.PlayerRankingUpdatedEvent.name(),
                PlayerRankingUpdatedEventPayload.from(event));
        message.setCorrelationid(event.matchId().toString());
        String json;
        try {
            json = objectMapper.writeValueAsString(message);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("PlayerRankingUpdatedEvent could not be serialized", e);
        }
        ProducerRecord<UUID, String> record = new ProducerRecord<>(topic, event.teamId().teamId(), json);
        record.headers().add("type", message.getType().getBytes(StandardCharsets.UTF_8));
        // asynchronous send; with acks=all the broker confirms once all in-sync replicas have the message
        try {
            kafkaTemplate.send(record).whenComplete((result, error) -> {
                if (error != null) {
                    logFailure(message, event, error);
                } else {
                    log.info("Published {} for team {} to {}-{}@{}", message.getType(), event.teamId(), topic,
                            result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                }
            });
        } catch (RuntimeException e) {
            // send() itself throws if the producer cannot be created or the broker metadata is not available
            // within max.block.ms - the ranking is already updated, so log instead of failing the request
            logFailure(message, event, e);
        }
    }

    private void logFailure(Message<?> message, PlayerRankingUpdated event, Throwable error) {
        log.error("Could not publish {} for team {} (match {}): {}", message.getType(), event.teamId(), event.matchId(), error.getMessage());
    }
}
