package de.rwth.matchday.notification.adapter.in.messaging.mqtt;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.notification.domain.MatchId;
import de.rwth.matchday.notification.domain.NotificationEventType;
import de.rwth.matchday.notification.domain.PlayerId;
import de.rwth.matchday.notification.domain.TeamId;
import de.rwth.matchday.notification.port.in.ProcessNotificationEventUseCase;
import de.rwth.matchday.notification.port.in.ProcessNotificationEventUseCase.MatchSummary;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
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
public class MqttNotificationSubscriber implements MqttCallbackExtended {

    private static final Logger log = LoggerFactory.getLogger(MqttNotificationSubscriber.class);
    private static final String[] TOPIC_FILTERS = {
            "matchday/calendar/+/events/#",
            "matchday/availability/+/events/request-started",
            "matchday/lineup/+/events/#"
    };
    private static final String DLQ_PREFIX = "matchday/dlq/";

    private final ObjectMapper objectMapper;
    private final ProcessNotificationEventUseCase processUseCase;
    private final String brokerUrl;
    private final String clientId;
    private final int qos;
    private final boolean sendIndividualMatchScheduled;

    private final Set<UUID> processedEventIds = ConcurrentHashMap.newKeySet();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private MqttClient client;

    public MqttNotificationSubscriber(
            ObjectMapper objectMapper,
            ProcessNotificationEventUseCase processUseCase,
            @Value("${mqtt.broker.url:tcp://localhost:1883}") String brokerUrl,
            @Value("${mqtt.client.id:notification-service}") String clientId,
            @Value("${mqtt.qos:1}") int qos,
            @Value("${notification.calendar.send-individual-scheduled:false}") boolean sendIndividualMatchScheduled) {
        this.objectMapper = objectMapper;
        this.processUseCase = processUseCase;
        this.brokerUrl = brokerUrl;
        this.clientId = clientId + "-sub";
        this.qos = qos;
        this.sendIndividualMatchScheduled = sendIndividualMatchScheduled;
    }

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
                int[] qosLevels = new int[TOPIC_FILTERS.length];
                Arrays.fill(qosLevels, qos);
                client.subscribe(TOPIC_FILTERS, qosLevels);
                log.info("MQTT Subscriber connected to {} and subscribed to {} (QoS {})",
                        serverURI, Arrays.toString(TOPIC_FILTERS), qos);
            } catch (MqttException e) {
                log.error("Failed to subscribe to notification topics: {}", e.getMessage(), e);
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
            JsonNode root = objectMapper.readTree(rawPayload);
            UUID eventId = firstUuid(root, "eventId", "id");
            if (eventId != null && !processedEventIds.add(eventId)) {
                log.info("Skipping duplicate notification eventId={}", eventId);
                return;
            }

            String rawType = firstText(root, "eventType", "type");
            Optional<NotificationEventType> mappedType = resolveEventType(topic, rawType);
            if (mappedType.isEmpty()) {
                log.debug("Ignoring non-notifiable event '{}' on topic '{}'", rawType, topic);
                return;
            }

            NotificationEventType eventType = mappedType.get();
            if (eventType == NotificationEventType.MATCH_SCHEDULED && !sendIndividualMatchScheduled) {
                log.debug("Skipping individual MatchScheduled email on '{}' (covered by ScheduleImported)", topic);
                return;
            }

            JsonNode body = root.hasNonNull("data") ? root.get("data") : root;
            UUID resolvedMatchId = firstUuid(body, "matchId", "aggregateId");
            Instant resolvedKickoff = firstInstant(body, "kickoffAt", "startTimestamp");

            Set<PlayerId> playerIds = readUuidSet(body, "playerIds").stream()
                    .map(PlayerId::new)
                    .collect(Collectors.toUnmodifiableSet());

            Set<TeamId> teamIds = new LinkedHashSet<>();
            readUuidSet(body, "teamIds").forEach(id -> teamIds.add(new TeamId(id)));
            UUID singleTeamId = firstUuid(body, "teamId");
            if (singleTeamId != null) {
                teamIds.add(new TeamId(singleTeamId));
            }

            String homeTeam = firstText(body, "homeTeam");
            String guestTeam = firstText(body, "guestTeam");
            Integer matchDay = firstInt(body, "matchDay");
            String season = firstText(body, "season");
            String location = firstText(body, "matchLocation");
            String details = firstText(body, "details", "rationale");
            if (eventType == NotificationEventType.AVAILABILITY_REQUESTED
                    && body.path("rescheduled").asBoolean(false)
                    && (details == null || details.isBlank())) {
                details = "This match was rescheduled — please re-confirm your availability.";
            }

            List<MatchSummary> scheduledMatches = readMatchSummaries(body);

            if (playerIds.isEmpty() && teamIds.isEmpty()) {
                log.info("Skipping MQTT notification event '{}' on '{}' with no recipients", rawType, topic);
                return;
            }

            processUseCase.process(new ProcessNotificationEventUseCase.NotificationEventCommand(
                    eventType,
                    resolvedMatchId == null ? null : new MatchId(resolvedMatchId),
                    playerIds,
                    Set.copyOf(teamIds),
                    resolvedKickoff,
                    location,
                    homeTeam,
                    guestTeam,
                    matchDay,
                    season,
                    details,
                    scheduledMatches));
        } catch (Exception e) {
            log.error("Failed to process MQTT message on '{}', routing to DLQ: {}", topic, e.getMessage());
            routeToDlq(topic, rawPayload);
        }
    }

    private Optional<NotificationEventType> resolveEventType(String topic, String rawType) {
        String normalized = rawType == null ? "" : rawType.strip().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "scheduleimported", "scheduleimportedevent" -> Optional.of(NotificationEventType.SCHEDULE_IMPORTED);
            case "matchscheduled", "matchscheduledevent" -> Optional.of(NotificationEventType.MATCH_SCHEDULED);
            case "matchrescheduled", "matchrescheduledevent" -> Optional.of(NotificationEventType.MATCH_RESCHEDULED);
            case "availabilityrequeststarted", "availabilityrequeststartedevent" ->
                    Optional.of(NotificationEventType.AVAILABILITY_REQUESTED);
            case "lineupconfirmedevent", "lineuppublished", "lineupcreated" ->
                    Optional.of(NotificationEventType.LINEUP_PUBLISHED);
            case "lineupchangesuggestedevent", "lineupupdated", "lineuprecalculated" ->
                    Optional.of(NotificationEventType.LINEUP_UPDATED);
            case "matchreminder", "matchreminderevent" -> Optional.of(NotificationEventType.MATCH_REMINDER);
            default -> {
                if (topic.endsWith("/schedule-imported")) yield Optional.of(NotificationEventType.SCHEDULE_IMPORTED);
                if (topic.endsWith("/match-scheduled")) yield Optional.of(NotificationEventType.MATCH_SCHEDULED);
                if (topic.endsWith("/match-rescheduled")) yield Optional.of(NotificationEventType.MATCH_RESCHEDULED);
                if (topic.endsWith("/request-started")) yield Optional.of(NotificationEventType.AVAILABILITY_REQUESTED);
                if (topic.endsWith("/lineup-confirmed") || topic.endsWith("/lineup-published")) {
                    yield Optional.of(NotificationEventType.LINEUP_PUBLISHED);
                }
                if (topic.endsWith("/lineup-change-suggested") || topic.endsWith("/lineup-updated")) {
                    yield Optional.of(NotificationEventType.LINEUP_UPDATED);
                }
                if (topic.endsWith("/match-reminder")) yield Optional.of(NotificationEventType.MATCH_REMINDER);
                yield Optional.empty();
            }
        };
    }

    private static List<MatchSummary> readMatchSummaries(JsonNode body) {
        if (body == null || !body.hasNonNull("matches") || !body.get("matches").isArray()) {
            return List.of();
        }
        List<MatchSummary> out = new ArrayList<>();
        for (JsonNode m : body.get("matches")) {
            out.add(new MatchSummary(
                    m.path("matchDay").asInt(0),
                    firstInstant(m, "startTimestamp", "kickoffAt"),
                    firstInstant(m, "endTimestamp"),
                    firstText(m, "homeTeam"),
                    firstText(m, "guestTeam"),
                    firstText(m, "matchLocation"),
                    firstText(m, "season")));
        }
        return List.copyOf(out);
    }

    private static UUID firstUuid(JsonNode node, String... fields) {
        for (String f : fields) {
            if (node != null && node.hasNonNull(f) && !node.get(f).asText().isBlank()) {
                return UUID.fromString(node.get(f).asText());
            }
        }
        return null;
    }

    private static String firstText(JsonNode node, String... fields) {
        for (String f : fields) {
            if (node != null && node.hasNonNull(f) && !node.get(f).asText().isBlank()) {
                return node.get(f).asText();
            }
        }
        return null;
    }

    private static Integer firstInt(JsonNode node, String... fields) {
        for (String f : fields) {
            if (node != null && node.hasNonNull(f) && node.get(f).canConvertToInt()) {
                return node.get(f).asInt();
            }
        }
        return null;
    }

    private static Instant firstInstant(JsonNode node, String... fields) {
        String text = firstText(node, fields);
        return text == null ? null : Instant.parse(text);
    }

    private static Set<UUID> readUuidSet(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field) || !node.get(field).isArray()) return Set.of();
        Set<UUID> out = new LinkedHashSet<>();
        for (JsonNode n : node.get(field)) {
            if (n.isTextual() && !n.asText().isBlank()) {
                out.add(UUID.fromString(n.asText()));
            }
        }
        return Set.copyOf(out);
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