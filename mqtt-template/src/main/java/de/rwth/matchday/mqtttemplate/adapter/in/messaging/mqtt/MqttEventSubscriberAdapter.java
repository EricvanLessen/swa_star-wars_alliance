package de.rwth.matchday.mqtttemplate.adapter.in.messaging.mqtt;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.mqtttemplate.domain.ExampleEvent;
import de.rwth.matchday.mqtttemplate.port.in.HandleIncomingEventUseCase;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.eclipse.paho.client.mqttv3.IMqttClient;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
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
public class MqttEventSubscriberAdapter {

    private static final Logger log = LoggerFactory.getLogger(MqttEventSubscriberAdapter.class);

    private final HandleIncomingEventUseCase useCase;
    private final ObjectMapper mapper;
    private final String brokerUrl;
    private final String clientId;
    private final int qos;
    private final String topicFilter;

    // Idempotent Receiver guard (replace with a DB table once persistence is added in Ex 6)
    private final Set<UUID> processedEventIds = ConcurrentHashMap.newKeySet();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private IMqttClient client;

    /** Tolerant Reader DTO: ignores unknown fields added in future schema versions. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IncomingEventDto(
            UUID eventId,
            String eventType,
            String schemaVersion,
            Instant occurredAt,
            UUID aggregateId,
            String payload) {}

    public MqttEventSubscriberAdapter(
            HandleIncomingEventUseCase useCase,
            ObjectMapper mapper,
            @Value("${mqtt.broker.url}") String brokerUrl,
            @Value("${mqtt.client.id}") String clientId,
            @Value("${mqtt.qos:1}") int qos,
            @Value("${mqtt.topic.prefix}") String topicPrefix) {
        this.useCase = useCase;
        this.mapper = mapper;
        this.brokerUrl = brokerUrl;
        this.clientId = clientId + "-sub";
        this.qos = qos;
        // Wildcard subscription: matches matchday/template/<any-id>/events/<any-event>
        this.topicFilter = topicPrefix + "/+/events/#";
    }

    @PostConstruct
    public void start() throws MqttException {
        this.client = new MqttClient(brokerUrl, clientId, new MemoryPersistence());
        MqttConnectOptions options = new MqttConnectOptions();
        options.setAutomaticReconnect(true);
        options.setCleanSession(false); // Keep queued QoS 1 messages while consumer is offline
        options.setConnectionTimeout(10);

        client.setCallback(new MqttCallbackExtended() {
            @Override
            public void connectComplete(boolean reconnect, String serverURI) {
                executor.submit(() -> subscribeToTopic(serverURI));
            }

            @Override
            public void messageArrived(String topic, MqttMessage message) {
                handleMessage(topic, message);
            }

            @Override
            public void connectionLost(Throwable cause) {
                log.warn("MQTT subscriber connection lost: {}", cause.getMessage());
            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {}
        });

        connectWithRetry(options);
    }

    private void subscribeToTopic(String serverURI) {
        try {
            client.subscribe(topicFilter, qos);
            log.info("MQTT Subscriber connected to {} and subscribed to '{}' (QoS {})",
                    serverURI, topicFilter, qos);
        } catch (MqttException e) {
            log.error("Failed to subscribe to '{}'", topicFilter, e);
        }
    }

    private void handleMessage(String topic, MqttMessage message) {
        try {
            var dto = mapper.readValue(message.getPayload(), IncomingEventDto.class);

            if (dto.eventId() != null && !processedEventIds.add(dto.eventId())) {
                log.debug("Duplicate MQTT event {} ignored", dto.eventId());
                return;
            }

            // Anti-Corruption Layer: translate external DTO into this service's domain model
            ExampleEvent domainEvent = new ExampleEvent(
                    dto.eventId(),
                    dto.aggregateId(),
                    dto.eventType(),
                    dto.payload(),
                    dto.occurredAt());

            useCase.handle(domainEvent);
        } catch (Exception e) {
            log.error("Poison/invalid MQTT message on '{}': {}", topic, e.getMessage());
            byte[] rawPayload = message.getPayload();
            executor.submit(() -> publishToDeadLetter(topic, rawPayload));
        }
    }

    private void publishToDeadLetter(String originalTopic, byte[] rawPayload) {
        try {
            if (client != null && client.isConnected()) {
                MqttMessage dlq = new MqttMessage(rawPayload);
                dlq.setQos(1);
                dlq.setRetained(false);
                client.publish("matchday/dlq/" + originalTopic, dlq);
            }
        } catch (MqttException ex) {
            log.error("Failed to forward poison message to DLQ", ex);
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
                log.warn("MQTT subscriber connect attempt {}/5 failed: {}", attempt, e.getMessage());
                try { Thread.sleep(2000); } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
        throw last;
    }

    @PreDestroy
    public void stop() {
        executor.shutdownNow();
        try {
            if (client != null && client.isConnected()) {
                client.disconnect();
            }
            if (client != null) {
                client.close();
            }
        } catch (MqttException e) {
            log.warn("Error closing MQTT subscriber client", e);
        }
    }
}