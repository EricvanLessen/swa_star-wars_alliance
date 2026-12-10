package de.rwth.matchday.availability.adapter.in.messaging.kafka;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.availability.domain.MatchId;
import de.rwth.matchday.availability.domain.TeamId;
import de.rwth.matchday.availability.port.in.StartAvailabilityRequestUseCase;
import de.rwth.matchday.common.messages.kafka.Message;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnExpression("'${messaging.provider:none}' == 'kafka' || '${messaging.provider:none}' == 'hybrid'")
public class KafkaCalendarEventListener {

    private static final Logger log = LoggerFactory.getLogger(KafkaCalendarEventListener.class);

    private final ObjectMapper objectMapper;
    private final StartAvailabilityRequestUseCase startUseCase;
    private final Set<UUID> processedEventIds = ConcurrentHashMap.newKeySet();

    public KafkaCalendarEventListener(
            ObjectMapper objectMapper,
            StartAvailabilityRequestUseCase startUseCase) {
        this.objectMapper = objectMapper;
        this.startUseCase = startUseCase;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record CalendarEventData(
            UUID matchId,
            List<UUID> teamIds,
            Instant startTimestamp,
            String matchLocation,
            String homeTeam,
            String guestTeam) {}

    @KafkaListener(id = "availability-calendar-events", topics = "${messaging.topic.calendar-events}")
    public void onMessage(
            String payloadJson,
            @Header(name = "type", required = false) String messageType) {
        try {
            Message<CalendarEventData> message = objectMapper.readValue(
                    payloadJson, new TypeReference<>() {});

            String type = messageType != null ? messageType : message.getType();
            boolean isScheduled = "MatchScheduledEvent".equalsIgnoreCase(type)
                    || "MatchScheduled".equalsIgnoreCase(type);
            boolean isRescheduled = "MatchRescheduledEvent".equalsIgnoreCase(type)
                    || "MatchRescheduled".equalsIgnoreCase(type);
            if (!isScheduled && !isRescheduled) {
                return;
            }

            if (message.getId() != null && !processedEventIds.add(message.getId())) {
                log.info("Skipping duplicate calendar eventId={}", message.getId());
                return;
            }

            CalendarEventData data = message.getData();
            if (data == null || data.matchId() == null || data.startTimestamp() == null) {
                log.warn("Ignoring malformed calendar event id={}", message.getId());
                return;
            }
            if (data.teamIds() == null || data.teamIds().isEmpty()) {
                log.info("Skipping calendar event {} with no registered teamIds", message.getId());
                return;
            }

            Set<TeamId> teamIds = data.teamIds().stream()
                    .map(TeamId::new)
                    .collect(Collectors.toUnmodifiableSet());

            startUseCase.startOrRefresh(new StartAvailabilityRequestUseCase.StartAvailabilityCommand(
                    new MatchId(data.matchId()),
                    teamIds,
                    data.startTimestamp(),
                    data.matchLocation(),
                    data.homeTeam(),
                    data.guestTeam(),
                    isRescheduled));
        } catch (Exception e) {
            log.error("Failed to process Kafka calendar event (type={}): {}", messageType, e.getMessage(), e);
        }
    }
}