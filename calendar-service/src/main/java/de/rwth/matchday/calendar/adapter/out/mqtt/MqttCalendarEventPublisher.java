package de.rwth.matchday.calendar.adapter.out.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.calendar.domain.ScheduledMatch;
import de.rwth.matchday.calendar.domain.TeamId;
import de.rwth.matchday.calendar.port.out.PublishCalendarEventPort;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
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
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import java.util.Comparator;

@Component
@ConditionalOnExpression("'${messaging.provider:none}' == 'mqtt' || '${messaging.provider:none}' == 'hybrid'")
public class MqttCalendarEventPublisher implements PublishCalendarEventPort {

    private static final Logger log = LoggerFactory.getLogger(MqttCalendarEventPublisher.class);
    private static final String STATUS_TOPIC = "matchday/calendar/status";
    private static final String SCHEMA_VERSION = "1.0";

    private final ObjectMapper objectMapper;
    private final String brokerUrl;
    private final String clientId;
    private final int qos;
    private MqttClient client;

    public MqttCalendarEventPublisher(
            ObjectMapper objectMapper,
            @Value("${mqtt.broker.url:tcp://localhost:1883}") String brokerUrl,
            @Value("${mqtt.client.id:calendar-service}") String clientId,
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

    record CalendarIntegrationEvent(
            UUID eventId,
            String eventType,
            String schemaVersion,
            Instant occurredAt,
            UUID correlationId,
            UUID aggregateId,
            List<UUID> teamIds,
            Instant startTimestamp,
            Instant endTimestamp,
            String homeTeam,
            String guestTeam,
            String matchLocation,
            String season,
            int matchDay,
            String details) {}

    @Override
    public void publishMatchScheduled(ScheduledMatch match) {
        String details = match.getHomeTeam() + " vs " + match.getGuestTeam() + " (Matchday " + match.getMatchDay() + ")";
        publishEvent(match, "MatchScheduled", "match-scheduled", details);
    }

    @Override
    public void publishMatchRescheduled(ScheduledMatch match) {
        String details = match.getHomeTeam() + " vs " + match.getGuestTeam() + " was rescheduled";
        publishEvent(match, "MatchRescheduled", "match-rescheduled", details);
    }

    @Override
    public void publishMatchReminder(ScheduledMatch match) {
        String details = "Reminder: " + match.getHomeTeam() + " vs " + match.getGuestTeam() + " in 3 days";
        publishEvent(match, "MatchReminder", "match-reminder", details);
    }

    private void publishEvent(ScheduledMatch match, String eventType, String topicSlug, String details) {
        UUID matchId = match.getId().value();
        var event = new CalendarIntegrationEvent(
                UUID.randomUUID(),
                eventType,
                SCHEMA_VERSION,
                Instant.now(),
                matchId,
                matchId,
                match.getTeamIds().stream().map(TeamId::value).toList(),
                match.getTimeSlot().start(),
                match.getTimeSlot().end(),
                match.getHomeTeam(),
                match.getGuestTeam(),
                match.getMatchLocation(),
                match.getSeason(),
                match.getMatchDay(),
                details);

        String topic = "matchday/calendar/" + matchId + "/events/" + topicSlug;
        try {
            byte[] payload = objectMapper.writeValueAsBytes(event);
            publishRaw(topic, payload, qos, false);
            log.info("Published {} to '{}'", eventType, topic);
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

    record ScheduledMatchSummary(
            UUID matchId,
            int matchDay,
            Instant startTimestamp,
            Instant endTimestamp,
            String homeTeam,
            String guestTeam,
            String matchLocation,
            String season) {}

    record ScheduleImportedEvent(
            UUID eventId,
            String eventType,
            String schemaVersion,
            Instant occurredAt,
            List<UUID> teamIds,
            String season,
            List<ScheduledMatchSummary> matches) {}

    @Override
    public void publishScheduleImported(List<ScheduledMatch> matches) {
        if (matches == null || matches.isEmpty()) return;

        List<UUID> allTeamIds = matches.stream()
                .flatMap(m -> m.getTeamIds().stream())
                .map(TeamId::value)
                .distinct()
                .toList();

        List<ScheduledMatchSummary> summaries = matches.stream()
                .sorted(Comparator.comparing(m -> m.getTimeSlot().start()))
                .map(m -> new ScheduledMatchSummary(
                        m.getId().value(),
                        m.getMatchDay(),
                        m.getTimeSlot().start(),
                        m.getTimeSlot().end(),
                        m.getHomeTeam(),
                        m.getGuestTeam(),
                        m.getMatchLocation(),
                        m.getSeason()))
                .toList();

        var event = new ScheduleImportedEvent(
                UUID.randomUUID(),
                "ScheduleImported",
                SCHEMA_VERSION,
                Instant.now(),
                allTeamIds,
                matches.get(0).getSeason(),
                summaries);

        String topic = "matchday/calendar/schedule/events/schedule-imported";
        try {
            byte[] payload = objectMapper.writeValueAsBytes(event);
            publishRaw(topic, payload, qos, false);
            log.info("Published ScheduleImported ({} matches) to '{}'", summaries.size(), topic);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to publish MQTT event to " + topic, e);
        }
    }
}