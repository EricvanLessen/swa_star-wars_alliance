package de.rwth.matchday.lineup.adapter.out.messaging.kafka;

import de.rwth.matchday.common.messages.kafka.CorrelationContext;
import de.rwth.matchday.common.messages.kafka.Message;
import de.rwth.matchday.lineup.adapter.out.messaging.EventType;
import de.rwth.matchday.lineup.adapter.out.messaging.LineupChangeSuggestedEventPayload;
import de.rwth.matchday.lineup.adapter.out.messaging.LineupConfirmedEventPayload;
import de.rwth.matchday.lineup.domain.model.lineup.LineupConfirmed;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupChangeSuggested;
import de.rwth.matchday.lineup.port.out.PublishLineupEventPort;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * (outgoing) Kafka adapter - publishes lineup events to the topic "lineup".
 * Key = matchId: all events of one match land in the same partition and keep their order.
 */
@Slf4j
@Component
@ConditionalOnExpression("'${messaging.provider:none}' == 'kafka' || '${messaging.provider:none}' == 'hybrid'")
public class KafkaLineupEventPublisher implements PublishLineupEventPort {
    private final KafkaTemplate<UUID, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public KafkaLineupEventPublisher(KafkaTemplate<UUID, String> kafkaTemplate, ObjectMapper objectMapper,
                                     @Value("${messaging.topic.lineup-events}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    @Override
    public void publishLineupConfirmed(LineupConfirmed event) {
        send(EventType.LineupConfirmedEvent, LineupConfirmedEventPayload.from(event), event.matchId().matchId(), event.lineupId().toString());
    }
    public void publishLineupsProposed(List<LineupConfirmed> events) {
        send(EventType.LineupsProposedEvent, events.stream().map(LineupConfirmedEventPayload::from).toList(), UUID.randomUUID(), CorrelationContext.get()); //TODO the UUID must be the message key from the received All_Availability_submitted Event!!!
    }
    @Override
    public void publishLineupChangeSuggested(LineupChangeSuggested event) {
        send(EventType.LineupChangeSuggestedEvent, LineupChangeSuggestedEventPayload.from(event), event.matchId().matchId(),
                event.recommendationId().toString());
    }

    private void send(EventType type, Object payload, UUID key, String correlationId) {
        Message<Object> message = new Message<>(type.name(), payload);
        message.setSource("lineup");
        message.setCorrelationid(UUID.fromString(correlationId));
        String json;
        try {
            json = objectMapper.writeValueAsString(message);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(type + " could not be serialized", e);
        }
        ProducerRecord<UUID, String> record = new ProducerRecord<>(topic, key, json);
        record.headers().add("type", message.getType().getBytes(StandardCharsets.UTF_8));
        // asynchronous send; with acks=all the broker confirms once all in-sync replicas have the message
        try {
            kafkaTemplate.send(record).whenComplete((result, error) -> {
                if (error != null) {
                    logFailure(type, correlationId, error);
                } else {
                    log.info("Published {} ({}) to {}-{}@{}", type, correlationId, topic,
                            result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                }
            });
        } catch (RuntimeException e) {
            // send() itself throws if the producer cannot be created or the broker metadata is not available
            // within max.block.ms - the state change already happened, so log instead of failing the request
            logFailure(type, correlationId, e);
        }
    }

    private void logFailure(EventType type, String correlationId, Throwable error) {
        log.error("Could not publish {} ({}): {}", type, correlationId, error.getMessage());
    }
}
