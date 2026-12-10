package de.rwth.matchday.availability.adapter.out.messaging.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.availability.domain.AvailabilityStatus;
import de.rwth.matchday.availability.domain.MatchAvailability;
import de.rwth.matchday.availability.domain.PlayerId;
import de.rwth.matchday.availability.domain.TeamId;
import de.rwth.matchday.availability.port.out.PublishAvailabilityEventPort;
import de.rwth.matchday.common.messages.kafka.Message;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnExpression("'${messaging.provider:none}' == 'kafka' || '${messaging.provider:none}' == 'hybrid'")
public class KafkaAvailabilityEventPublisher implements PublishAvailabilityEventPort {

    private static final Logger log = LoggerFactory.getLogger(KafkaAvailabilityEventPublisher.class);

    private final KafkaTemplate<UUID, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String availabilityTopic;

    public KafkaAvailabilityEventPublisher(
            KafkaTemplate<UUID, String> kafkaTemplate,
            ObjectMapper objectMapper,
            @Value("${messaging.topic.availability-events}") String availabilityTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.availabilityTopic = availabilityTopic;
    }

    record AvailabilityRequestedData(
            UUID matchId,
            List<UUID> teamIds,
            List<UUID> playerIds,
            Instant kickoffAt,
            String matchLocation,
            String homeTeam,
            String guestTeam,
            boolean rescheduled) {}

    record AllAvailabilitiesCollectedData(
            UUID matchId,
            List<UUID> teamIds,
            Instant kickoffAt,
            String homeTeam,
            String guestTeam,
            Map<UUID, String> availabilities) {}

    record AvailabilityChangedData(
            UUID matchId,
            UUID changedPlayerId,
            String newStatus,
            String homeTeam,
            String guestTeam,
            Map<UUID, String> availabilities) {}

    @Override
    public void publishAvailabilityRequested(MatchAvailability availability, boolean rescheduled) {
        UUID matchId = availability.getMatchId().value();
        var data = new AvailabilityRequestedData(
                matchId,
                availability.getTeamIds().stream().map(TeamId::value).toList(),
                availability.getExpectedPlayers().stream().map(PlayerId::value).toList(),
                availability.getKickoffAt(),
                availability.getMatchLocation(),
                availability.getHomeTeam(),
                availability.getGuestTeam(),
                rescheduled);
        send(availabilityTopic, "AvailabilityRequestStartedEvent", matchId, data);
    }

    @Override
    public void publishAllAvailabilitiesCollected(MatchAvailability availability) {
        UUID matchId = availability.getMatchId().value();
        var data = new AllAvailabilitiesCollectedData(
                matchId,
                availability.getTeamIds().stream().map(TeamId::value).toList(),
                availability.getKickoffAt(),
                availability.getHomeTeam(),
                availability.getGuestTeam(),
                toUuidStatusMap(availability.getResponses()));
        send(availabilityTopic, "AllAvailabilitiesCollectedEvent", matchId, data);
    }

    @Override
    public void publishAvailabilityChanged(
            MatchAvailability availability, PlayerId changedPlayer, AvailabilityStatus newStatus) {
        UUID matchId = availability.getMatchId().value();
        var data = new AvailabilityChangedData(
                matchId,
                changedPlayer.value(),
                newStatus.name(),
                availability.getHomeTeam(),
                availability.getGuestTeam(),
                toUuidStatusMap(availability.getResponses()));
        send(availabilityTopic, "AvailabilityChangedEvent", matchId, data);
    }

    private Map<UUID, String> toUuidStatusMap(Map<PlayerId, AvailabilityStatus> responses) {
        Map<UUID, String> map = new LinkedHashMap<>();
        responses.forEach((playerId, status) -> map.put(playerId.value(), status.name()));
        return map;
    }

    private void send(String topic, String eventType, UUID matchId, Object payload) {
        Message<Object> message = new Message<>(eventType, payload);
        message.setCorrelationid(matchId);

        String json;
        try {
            json = objectMapper.writeValueAsString(message);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize " + eventType, e);
        }

        ProducerRecord<UUID, String> record = new ProducerRecord<>(topic, matchId, json);
        record.headers().add("type", eventType.getBytes(StandardCharsets.UTF_8));
        try {
            kafkaTemplate.send(record).whenComplete((result, error) -> {
                if (error != null) {
                    log.error("Failed to publish {} for match {}: {}", eventType, matchId, error.getMessage());
                } else {
                    log.info("Published {} for match {} to {}-{}@{}",
                            eventType, matchId, topic,
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset());
                }
            });
        } catch (RuntimeException e) {
            log.error("Failed to send {} for match {}: {}", eventType, matchId, e.getMessage());
        }
    }
}