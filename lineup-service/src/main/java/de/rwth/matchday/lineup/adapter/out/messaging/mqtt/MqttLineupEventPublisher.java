package de.rwth.matchday.lineup.adapter.out.messaging.mqtt;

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
import org.eclipse.paho.client.mqttv3.IMqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * (outgoing) MQTT adapter - publishes lineup events, not retained.
 * Topics: {prefix}/{matchId}/events/lineup-confirmed and .../lineup-change-suggested (same layout as the group's
 * mqtt-template), a subscriber for all matches uses {prefix}/+/events/lineup-confirmed.
 */
@Slf4j
@Component
@ConditionalOnExpression("'${messaging.provider:none}' == 'mqtt' || '${messaging.provider:none}' == 'hybrid'")
public class MqttLineupEventPublisher implements PublishLineupEventPort {
    private final IMqttClient mqttClient;
    private final MqttConnectOptions connectOptions;
    private final ObjectMapper objectMapper;
    private final String topicPrefix;
    private final int qos;

    public MqttLineupEventPublisher(IMqttClient mqttClient, MqttConnectOptions connectOptions, ObjectMapper objectMapper,
                                    @Value("${mqtt.topic.prefix}") String topicPrefix,
                                    @Value("${mqtt.qos:1}") int qos) {
        this.mqttClient = mqttClient;
        this.connectOptions = connectOptions;
        this.objectMapper = objectMapper;
        this.topicPrefix = topicPrefix;
        this.qos = qos;
    }

    @Override
    public void publishLineupConfirmed(LineupConfirmed event) {
        send(EventType.LineupConfirmedEvent, LineupConfirmedEventPayload.from(event), event.matchId(), "lineup-confirmed",
                event.lineupId().toString());
    }

    @Override
    public void publishLineupChangeSuggested(LineupChangeSuggested event) {
        send(EventType.LineupChangeSuggestedEvent, LineupChangeSuggestedEventPayload.from(event), event.matchId(),
                "lineup-change-suggested", event.recommendationId().toString());
    }

    private void send(EventType type, Object payload, MatchId matchId, String eventName, String correlationId) {
        Message<Object> message = new Message<>(type.name(), payload);
        message.setSource("lineup");
        message.setCorrelationid(UUID.fromString(correlationId));
        String topic = topicPrefix + "/" + matchId + "/events/" + eventName;
        try {
            MqttMessage mqttMessage = new MqttMessage(objectMapper.writeValueAsString(message).getBytes(StandardCharsets.UTF_8));
            mqttMessage.setQos(qos);
            mqttMessage.setRetained(false);
            ensureConnected();
            mqttClient.publish(topic, mqttMessage);
            log.info("Published {} ({}) to MQTT topic {}", type, correlationId, topic);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(type + " could not be serialized", e);
        } catch (MqttException e) {
            // the state change already happened - log instead of failing the request (see docs: outbox as next step)
            log.error("Could not publish {} ({}): {}", type, correlationId, e.getMessage());
        }
    }

    private synchronized void ensureConnected() throws MqttException {
        if (!mqttClient.isConnected()) {
            mqttClient.connect(connectOptions);
        }
    }
}
