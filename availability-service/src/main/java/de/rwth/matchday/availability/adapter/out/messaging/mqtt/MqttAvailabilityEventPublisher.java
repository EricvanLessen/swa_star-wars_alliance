package de.rwth.matchday.availability.adapter.out.messaging.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.availability.domain.AvailabilityStatus;
import de.rwth.matchday.availability.domain.MatchAvailability;
import de.rwth.matchday.availability.domain.PlayerId;
import de.rwth.matchday.availability.domain.TeamId;
import de.rwth.matchday.availability.port.out.PublishAvailabilityEventPort;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnExpression("'${messaging.provider:none}' == 'mqtt' || '${messaging.provider:none}' == 'hybrid'")
public class MqttAvailabilityEventPublisher implements PublishAvailabilityEventPort {

    private static final Logger log = LoggerFactory.getLogger(MqttAvailabilityEventPublisher.class);
    private static final String STATUS_TOPIC = "matchday/availability/status";
    private static final String SCHEMA_VERSION = "1.0";

    private final ObjectMapper objectMapper;
    private final String brokerUrl;
    private final String clientId;
    private final int qos;
    private MqttClient client;

    public MqttAvailabilityEventPublisher(
            ObjectMapper objectMapper,
            @Value("${mqtt.broker.url:tcp://localhost:1883}") String brokerUrl,
            @Value("${mqtt.client.id:availability-service}") String clientId,
            @Value("${mqtt.qos:1}") int qos) {
        this.objectMapper = objectMapper;
        this.brokerUrl = brokerUrl;
        this.clientId = clientId + "-pub";
        this.qos = qos;
    }

    @PostConstruct
    void connect() throws MqttException {
        client = new MqttClient(brokerUrl, clientId, new MemoryPersistence());
        MqttConnectOptions options = new MqttConnectOptions();
        options.setAutomaticReconnect(true);
        options.setCleanSession(true);
        options.setConnectionTimeout(10);
        options.setKeepAliveInterval(30);
        options.setWill(STATUS_TOPIC, "offline".getBytes(StandardCharsets.UTF_8), 1, true);

        client.connect(options);
        publishRaw(STATUS_TOPIC, "online".getBytes(StandardCharsets.UTF_8), 1, true);
        log.info("MQTT Publisher connected to {} as {}", brokerUrl, clientId);
    }

    @PreDestroy
    void disconnect() {
        if (client != null) {
            try {
                if (client.isConnected()) {
                    publishRaw(STATUS_TOPIC, "offline".getBytes(StandardCharsets.UTF_8), 1, true);
                    client.disconnect();
                }
                client.close();
            } catch (MqttException e) {
                log.warn("Error closing MQTT publisher: {}", e.getMessage());
            }
        }
    }

    record AvailabilityRequestedEvent(
            UUID eventId,
            String eventType,
            String schemaVersion,
            Instant occurredAt,
            UUID correlationId,
            UUID aggregateId,
            List<UUID> teamIds,
            List<UUID> playerIds,
            Instant kickoffAt,
            String matchLocation,
            String homeTeam,
            String guestTeam,
            boolean rescheduled) {}

    record AllAvailabilitiesCollectedEvent(
            UUID eventId,
            String eventType,
            String schemaVersion,
            Instant occurredAt,
            UUID correlationId,
            UUID aggregateId,
            List<UUID> teamIds,
            Instant kickoffAt,
            String homeTeam,
            String guestTeam,
            Map<UUID, String> availabilities) {}

    record AvailabilityChangedEvent(
            UUID eventId,
            String eventType,
            String schemaVersion,
            Instant occurredAt,
            UUID correlationId,
            UUID aggregateId,
            UUID changedPlayerId,
            String newStatus,
            String homeTeam,
            String guestTeam,
            Map<UUID, String> availabilities) {}

    @Override
    public void publishAvailabilityRequested(MatchAvailability availability, boolean rescheduled) {
        UUID matchId = availability.getMatchId().value();
        var event = new AvailabilityRequestedEvent(
                UUID.randomUUID(),
                "AvailabilityRequestStarted",
                SCHEMA_VERSION,
                Instant.now(),
                matchId,
                matchId,
                availability.getTeamIds().stream().map(TeamId::value).toList(),
                availability.getExpectedPlayers().stream().map(PlayerId::value).toList(),
                availability.getKickoffAt(),
                availability.getMatchLocation(),
                availability.getHomeTeam(),
                availability.getGuestTeam(),
                rescheduled);

        publishJson("matchday/availability/" + matchId + "/events/request-started", event);
    }

    @Override
    public void publishAllAvailabilitiesCollected(MatchAvailability availability) {
        UUID matchId = availability.getMatchId().value();
        var event = new AllAvailabilitiesCollectedEvent(
                UUID.randomUUID(),
                "AllAvailabilitiesCollected",
                SCHEMA_VERSION,
                Instant.now(),
                matchId,
                matchId,
                availability.getTeamIds().stream().map(TeamId::value).toList(),
                availability.getKickoffAt(),
                availability.getHomeTeam(),
                availability.getGuestTeam(),
                toUuidStatusMap(availability.getResponses()));

        publishJson("matchday/availability/" + matchId + "/events/all-collected", event);
    }

    @Override
    public void publishAvailabilityChanged(
            MatchAvailability availability, PlayerId changedPlayer, AvailabilityStatus newStatus) {
        UUID matchId = availability.getMatchId().value();
        var event = new AvailabilityChangedEvent(
                UUID.randomUUID(),
                "AvailabilityChanged",
                SCHEMA_VERSION,
                Instant.now(),
                matchId,
                matchId,
                changedPlayer.value(),
                newStatus.name(),
                availability.getHomeTeam(),
                availability.getGuestTeam(),
                toUuidStatusMap(availability.getResponses()));

        publishJson("matchday/availability/" + matchId + "/events/availability-changed", event);
    }

    private Map<UUID, String> toUuidStatusMap(Map<PlayerId, AvailabilityStatus> responses) {
        Map<UUID, String> map = new LinkedHashMap<>();
        responses.forEach((playerId, status) -> map.put(playerId.value(), status.name()));
        return map;
    }

    private void publishJson(String topic, Object event) {
        try {
            byte[] payload = objectMapper.writeValueAsBytes(event);
            publishRaw(topic, payload, qos, false);
            log.info("Published {} to '{}'", event.getClass().getSimpleName(), topic);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to publish MQTT event to " + topic, e);
        }
    }

    private void publishRaw(String topic, byte[] payload, int messageQos, boolean retained) throws MqttException {
        MqttMessage message = new MqttMessage(payload);
        message.setQos(messageQos);
        message.setRetained(retained);
        client.publish(topic, message);
    }
}