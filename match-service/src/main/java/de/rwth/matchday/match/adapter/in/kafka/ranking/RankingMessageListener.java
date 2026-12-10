package de.rwth.matchday.match.adapter.in.kafka.ranking;

import de.rwth.matchday.common.messages.kafka.CorrelationContext;
import de.rwth.matchday.common.messages.kafka.Message;
import de.rwth.matchday.match.adapter.in.kafka.EventType;
import de.rwth.matchday.match.adapter.in.kafka.lineup.ConfirmMatchCommandPayload;
import de.rwth.matchday.match.port.in.ConfirmMatchResultUseCase;
import de.rwth.matchday.match.port.in.FinalizeMatchUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.LinkedHashSet;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public class RankingMessageListener {
    private static final int REMEMBERED_MESSAGES = 1000;
    private final FinalizeMatchUseCase finalizeMatchUseCase;
    private final ConfirmMatchResultUseCase confirmMatchResultUseCase;
    private final ObjectMapper objectMapper;
    // idempotent receiver: Kafka delivers at least once, a redelivered event must not start the checks again
    private final LinkedHashSet<UUID> processedMessageIds = new LinkedHashSet<>();


    @Transactional
    @KafkaListener(id = "match-ranking-listener", groupId = "${kafka.group}:match-service", topics = "${matchday.ranking.topic-name}")
    public void messageReceived(String messagePayloadJson, @Header("type") String messageType, @Header(name = KafkaHeaders.RECEIVED_KEY, required = true) UUID key) {
        if (processedMessageIds.contains(key)) {
            return;
        }
        if (processedMessageIds.size() >= REMEMBERED_MESSAGES) {
            processedMessageIds.removeLast();
        }
        try {
            if (EventType.FinalizeMatchCommand.name().equals(messageType)) {
                processedMessageIds.add(key);
                Message<FinalizeMatchCommandPayload> message = objectMapper.readValue(messagePayloadJson, new TypeReference<Message<FinalizeMatchCommandPayload>>() {
                });
                //use CorrelationContext to get consistent correlation id without passing it through Application Layer
                CorrelationContext.set(message.getCorrelationid().toString());

                FinalizeMatchCommandPayload finalizeMatchCommandPayload = message.getData();
                finalizeMatchUseCase.finalizeMatch(finalizeMatchCommandPayload.toFinalizeMatchCommand());
            }else if(EventType.ConfirmMatchCommand.name().equals(messageType)){
                processedMessageIds.add(key);
                Message<ConfirmMatchCommandPayload> message = objectMapper.readValue(messagePayloadJson, new TypeReference<Message<ConfirmMatchCommandPayload>>() {
                });
                //use CorrelationContext to get consistent correlation id without passing it through Application Layer
                CorrelationContext.set(message.getCorrelationid().toString());

                ConfirmMatchCommandPayload confirmMatchCommandPayload = message.getData();
                confirmMatchResultUseCase.confirmResult(confirmMatchCommandPayload.toMatchId());
            }
        } finally {
            CorrelationContext.clear();
        }
    }
}
