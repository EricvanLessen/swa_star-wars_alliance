package de.rwth.matchday.availability.adapter.in.messaging.mqtt;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.availability.domain.MatchId;
import de.rwth.matchday.availability.domain.TeamId;
import de.rwth.matchday.availability.port.in.StartAvailabilityRequestUseCase;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;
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
public class MqttCalendarEventSubscriber implements MqttCallbackExtended {

    private static final Logger log = LoggerFactory.getLogger(MqttCalendarEventSubscriber.class);
    private static final String TOPIC_FILTER = "matchday/calendar/+/events/#";
    private static final String DLQ_PREFIX = "matchday/dlq/";

    private final ObjectMapper objectMapper;
    private final StartAvailabilityRequestUseCase startUseCase;
    private final String brokerUrl;
    private final String clientId;
    private final int qos;

    private final Set<UUID> processedEventIds = ConcurrentHashMap.newKeySet();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private MqttClient client;

    public MqttCalendarEventSubscriber(
            ObjectMapper objectMapper,
            StartAvailabilityRequestUseCase startUseCase,
            @Value("${mqtt.broker.url:tcp://localhost:1883}") String brokerUrl,
            @Value("${mqtt.client.id:availability-service}") String clientId,
            @Value("${mqtt.qos:1}") int qos) {
        this.objectMapper = objectMapper;
        this.startUseCase = startUseCase;
        this.brokerUrl = brokerUrl;
        this.clientId = clientId + "-sub";
        this.qos = qos;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record CalendarEventDto(
            UUID eventId,
            String eventType,
            UUID aggregateId,
            List<UUID> teamIds,
            Instant startTimestamp,
            String matchLocation,
            String homeTeam,
            String guestTeam) {}

    @PostConstruct
    void connect() throws MqttException {
        client = new MqttClient(brokerUrl, clientId, new MemoryPersistence());
        client.setCallback(this);

        MqttConnectOptions options = new MqttConnectOptions();
        options.setAutomaticReconnect(true);
        options.setCleanSession(false);
        options.setConnectionTimeout(10);
        options.setKeepAliveInterval(30);

        client.connect(options);
    }

    @PreDestroy
    void disconnect() {
        executor.shutdownNow();
        if (client != null) {
            try {
                if (client.isConnected()) client.disconnect();
                client.close();
            } catch (MqttException e) {
                log.warn("Error closing MQTT subscriber: {}", e.getMessage());
            }
        }
    }

    @Override
    public void connectComplete(boolean reconnect, String serverURI) {
        executor.submit(() -> {
            try {
                client.subscribe(TOPIC_FILTER, qos);
                log.info("MQTT Subscriber connected to {} (reconnect={}) and subscribed to '{}' (QoS {})",
                        serverURI, reconnect, TOPIC_FILTER, qos);
            } catch (MqttException e) {
                log.error("Failed to subscribe to '{}': {}", TOPIC_FILTER, e.getMessage(), e);
            }
        });
    }

    @Override
    public void connectionLost(Throwable cause) {
        log.warn("MQTT Subscriber lost connection: {}", cause == null ? "unknown" : cause.getMessage());
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) {
        byte[] rawPayload = message.getPayload();
        executor.submit(() -> handleMessage(topic, rawPayload));
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {}

    private void handleMessage(String topic, byte[] rawPayload) {
        try {
            CalendarEventDto dto = objectMapper.readValue(rawPayload, CalendarEventDto.class);
            if (dto.eventId() != null && !processedEventIds.add(dto.eventId())) {
                log.info("Skipping duplicate calendar eventId={}", dto.eventId());
                return;
            }

            boolean isScheduled = "MatchScheduled".equalsIgnoreCase(dto.eventType())
                    || topic.endsWith("/match-scheduled");
            boolean isRescheduled = "MatchRescheduled".equalsIgnoreCase(dto.eventType())
                    || topic.endsWith("/match-rescheduled");
            if (!isScheduled && !isRescheduled) {
                log.debug("Ignoring calendar event '{}' on topic '{}'", dto.eventType(), topic);
                return;
            }

            if (dto.aggregateId() == null || dto.startTimestamp() == null) {
                throw new IllegalArgumentException("Missing required fields in calendar event on topic " + topic);
            }
            if (dto.teamIds() == null || dto.teamIds().isEmpty()) {
                log.info("Skipping calendar event {} with no registered teamIds", dto.eventId());
                return;
            }

            Set<TeamId> teamIds = dto.teamIds().stream()
                    .map(TeamId::new)
                    .collect(Collectors.toUnmodifiableSet());

            var command = new StartAvailabilityRequestUseCase.StartAvailabilityCommand(
                    new MatchId(dto.aggregateId()),
                    teamIds,
                    dto.startTimestamp(),
                    dto.matchLocation(),
                    dto.homeTeam(),
                    dto.guestTeam(),
                    isRescheduled);

            startUseCase.startOrRefresh(command);
        } catch (Exception e) {
            log.error("Failed to process MQTT message on '{}', routing to DLQ: {}", topic, e.getMessage());
            routeToDlq(topic, rawPayload);
        }
    }

    private void routeToDlq(String originalTopic, byte[] rawPayload) {
        try {
            MqttMessage dlqMessage = new MqttMessage(rawPayload);
            dlqMessage.setQos(1);
            dlqMessage.setRetained(false);
            client.publish(DLQ_PREFIX + originalTopic, dlqMessage);
        } catch (MqttException ex) {
            log.error("Failed to publish message to DLQ for topic '{}': {}", originalTopic, ex.getMessage());
        }
    }
}