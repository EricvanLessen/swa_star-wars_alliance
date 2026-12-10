package de.rwth.matchday.calendar.adapter.out.messaging.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.calendar.domain.ScheduledMatch;
import de.rwth.matchday.calendar.port.out.PublishCalendarEventPort;
import de.rwth.matchday.common.messages.kafka.Message;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import java.util.List;

@Component
@ConditionalOnExpression("'${messaging.provider:none}' == 'kafka' || '${messaging.provider:none}' == 'hybrid'")
public class KafkaCalendarEventPublisher implements PublishCalendarEventPort {

    private static final Logger log = LoggerFactory.getLogger(KafkaCalendarEventPublisher.class);

    private final KafkaTemplate<UUID, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public KafkaCalendarEventPublisher(
            KafkaTemplate<UUID, String> kafkaTemplate,
            ObjectMapper objectMapper,
            @Value("${messaging.topic.calendar-events}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    @Override
    public void publishMatchScheduled(ScheduledMatch match) {
        String details = match.getHomeTeam() + " vs " + match.getGuestTeam()
                + " (Matchday " + match.getMatchDay() + ")";
        send("MatchScheduledEvent", match, details);
    }

    @Override
    public void publishMatchRescheduled(ScheduledMatch match) {
        String details = match.getHomeTeam() + " vs " + match.getGuestTeam() + " was rescheduled";
        send("MatchRescheduledEvent", match, details);
    }

    @Override
    public void publishMatchReminder(ScheduledMatch match) {
        String details = "Reminder: " + match.getHomeTeam() + " vs " + match.getGuestTeam() + " in 3 days";
        send("MatchReminderEvent", match, details);
    }

    private void send(String eventType, ScheduledMatch match, String details) {
        UUID matchId = match.getId().value();
        Message<CalendarEventPayload> message = new Message<>(eventType, CalendarEventPayload.from(match, details));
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

    @Override
    public void publishScheduleImported(List<ScheduledMatch> matches) {
        log.debug("ScheduleImported summary ({} matches) handled via MQTT notification channel",
                matches == null ? 0 : matches.size());
    }
}