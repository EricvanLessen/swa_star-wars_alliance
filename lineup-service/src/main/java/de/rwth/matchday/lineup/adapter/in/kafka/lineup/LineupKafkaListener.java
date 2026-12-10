package de.rwth.matchday.lineup.adapter.in.kafka.lineup;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.common.messages.kafka.CorrelationContext;
import de.rwth.matchday.common.messages.kafka.Message;
import de.rwth.matchday.lineup.adapter.in.flow.FlowVariables;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.operaton.bpm.engine.RuntimeService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * (incoming) Kafka adapter + glue code to the workflow engine: All_Availabilities_Submitted of availability-service
 * starts one LineupProposalProcess per match and team (message start event, business key matchId:teamId).
 */
@Slf4j
@RequiredArgsConstructor
@Component
@ConditionalOnExpression("'${messaging.provider:none}' == 'kafka' || '${messaging.provider:none}' == 'hybrid'")
public class LineupKafkaListener {
    private static final int REMEMBERED_MESSAGES = 1000;

    private final ObjectMapper objectMapper;
    private final ObjectProvider<RuntimeService> runtimeServiceProvider;
    // idempotent receiver: Kafka delivers at least once, a redelivered event must not start the workflow again
    private final Map<UUID, Boolean> processedMessageIds = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, Boolean> eldest) {
            return size() > REMEMBERED_MESSAGES;
        }
    };

    @KafkaListener(id = "lineup-listener", topics = "${messaging.topic.lineup-events}")
    public synchronized void messageReceived(String messagePayloadJson,
                                             @Header(name = "type", required = false) String messageType) {
        if (!EventType.All_Availabilities_Submitted.name().equals(messageType)) {
            return;
        }
        try {
            Message<AllAvailabilitiesReceivedEventPayload> message = objectMapper.readValue(messagePayloadJson,
                    new TypeReference<>() {
                    });
            if (processedMessageIds.containsKey(message.getId())) {
                log.info("Ignoring redelivered {} {}", messageType, message.getId());
                return;
            }
            if (message.getCorrelationid() != null) {
                CorrelationContext.set(message.getCorrelationid().toString());
            }
            RuntimeService runtimeService = runtimeServiceProvider.getIfAvailable();
            if (runtimeService == null) {
                log.info("Workflow engine disabled - {} {} is not processed", messageType, message.getId());
                return;
            }
            for (AvailabilityReceivedEventPayload availability : message.getData().availablePlayers()) {
                startLineupProposal(runtimeService, messageType, availability);
            }
            processedMessageIds.put(message.getId(), Boolean.TRUE);
        } catch (Exception e) {
            // a broken message must not block the partition - log and skip
            log.error("Could not process {} message: {}", messageType, e.getMessage());
        } finally {
            CorrelationContext.clear();
        }
    }

    private void startLineupProposal(RuntimeService runtimeService, String messageName, AvailabilityReceivedEventPayload availability) {
        // the availability id is the id of the match the players submitted their availability for
        String matchId = availability.id().toString();
        String teamId = availability.teamId().toString();
        Map<String, Object> variables = new LinkedHashMap<>();
        variables.put(FlowVariables.MATCH_ID, matchId);
        variables.put(FlowVariables.TEAM_ID, teamId);
        variables.put(FlowVariables.AVAILABLE_PLAYERS, availability.availablePlayers() == null ? ""
                : availability.availablePlayers().stream().map(UUID::toString).collect(Collectors.joining(",")));
        String processInstanceId = runtimeService
                .startProcessInstanceByMessage(messageName, matchId + ":" + teamId, variables)
                .getId();
        log.info("Started lineup proposal workflow {} for match {} team {}", processInstanceId, matchId, teamId);
    }
}
