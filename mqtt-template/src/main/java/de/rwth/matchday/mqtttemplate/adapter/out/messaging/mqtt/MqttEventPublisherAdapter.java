package de.rwth.matchday.mqtttemplate.adapter.out.messaging.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.mqtttemplate.domain.ExampleEvent;
import de.rwth.matchday.mqtttemplate.port.out.PublishEventPort;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.eclipse.paho.client.mqttv3.IMqttClient;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "messaging.provider", havingValue = "mqtt")
public class MqttEventPublisherAdapter implements PublishEventPort {

    private static final Logger log = LoggerFactory.getLogger(MqttEventPublisherAdapter.class);

    private final ObjectMapper mapper;
    private final String brokerUrl;
    private final String clientId;
    private final int qos;
    private final String topicPrefix;
    private IMqttClient client;

    /** Published Language contract sent over the wire (decoupled from internal domain model). */
    public record IntegrationEventDto(
            UUID eventId,
            String eventType,
            String schemaVersion,
            Instant occurredAt,
            String correlationId,
            UUID aggregateId,
            String payload) {}

    public MqttEventPublisherAdapter(
            ObjectMapper mapper,
            @Value("${mqtt.broker.url}") String brokerUrl,
            @Value("${mqtt.client.id}") String clientId,
            @Value("${mqtt.qos:1}") int qos,
            @Value("${mqtt.topic.prefix}") String topicPrefix) {
        this.mapper = mapper;
        this.brokerUrl = brokerUrl;
        this.clientId = clientId + "-pub";
        this.qos = qos;
        this.topicPrefix = topicPrefix;
    }

    @PostConstruct
    public void connect() throws MqttException {
        this.client = new MqttClient(brokerUrl, clientId, new MemoryPersistence());
        MqttConnectOptions options = new MqttConnectOptions();
        options.setAutomaticReconnect(true);
        options.setCleanSession(true);
        options.setConnectionTimeout(10);
        options.setWill(topicPrefix + "/status", "offline".getBytes(StandardCharsets.UTF_8), 1, true);

        connectWithRetry(options);
        client.publish(topicPrefix + "/status", "online".getBytes(StandardCharsets.UTF_8), 1, true);
        log.info("MQTT Publisher connected to {} as {}", brokerUrl, clientId);
    }

    @Override
    public void publish(ExampleEvent event) {
        try {
            var dto = new IntegrationEventDto(
                    event.eventId(),
                    event.eventType(),
                    "1.0",
                    event.occurredAt(),
                    event.aggregateId().toString(),
                    event.aggregateId(),
                    event.payload());

            byte[] bytes = mapper.writeValueAsBytes(dto);
            MqttMessage message = new MqttMessage(bytes);
            message.setQos(qos);
            message.setRetained(false); // Never retain transient business events

            String eventSlug = event.eventType().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9-]+", "-");
            String topic = topicPrefix + "/" + event.aggregateId() + "/events/" + eventSlug;

            client.publish(topic, message);
            log.info("Published MQTT event {} to topic '{}' (QoS {})", event.eventId(), topic, qos);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to publish event via MQTT", e);
        }
    }

    private void connectWithRetry(MqttConnectOptions options) throws MqttException {
        MqttException last = null;
        for (int attempt = 1; attempt <= 5; attempt++) {
            try {
                client.connect(options);
                return;
            } catch (MqttException e) {
                last = e;
                log.warn("MQTT publisher connect attempt {}/5 failed: {}", attempt, e.getMessage());
                try { Thread.sleep(2000); } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
        throw last;
    }

    @PreDestroy
    public void disconnect() {
        try {
            if (client != null && client.isConnected()) {
                client.publish(topicPrefix + "/status", "offline".getBytes(StandardCharsets.UTF_8), 1, true);
                client.disconnect();
            }
            if (client != null) {
                client.close();
            }
        } catch (MqttException e) {
            log.warn("Error closing MQTT publisher client", e);
        }
    }
}