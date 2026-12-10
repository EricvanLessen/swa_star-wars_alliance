package de.rwth.matchday.match.adapter.in.kafka.lineup;

import de.rwth.matchday.common.messages.kafka.CorrelationContext;
import de.rwth.matchday.common.messages.kafka.Message;
import de.rwth.matchday.match.adapter.in.kafka.EventType;
import de.rwth.matchday.match.adapter.in.kafka.ranking.FinalizeMatchCommandPayload;
import de.rwth.matchday.match.domain.model.match.Match;
import de.rwth.matchday.match.port.in.ConfirmMatchResultUseCase;
import de.rwth.matchday.match.port.in.CreateMatchUseCase;
import de.rwth.matchday.match.port.in.FinalizeMatchUseCase;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public class LineupMessageListener {

    //@Autowired
    private final CreateMatchUseCase createMatchUseCase;
    private final ObjectMapper objectMapper;
    private static final int REMEMBERED_MESSAGES = 1000;

    // idempotent receiver: Kafka delivers at least once, a redelivered event must not start the checks again
    private final LinkedHashSet<UUID> processedMessageIds = new LinkedHashSet<>();

    @Transactional
    @KafkaListener(id = "match-lineup-listener", groupId = "${kafka.group}:match-service", topics = "${matchday.lineup.topic-name}")
    public void messageReceived(String messagePayloadJson, @Header("type") String messageType, @Header(name = KafkaHeaders.RECEIVED_KEY, required = true) UUID key) {
        if (processedMessageIds.contains(key)) {
            return;
        }
        if (processedMessageIds.size() >= REMEMBERED_MESSAGES) {
            processedMessageIds.removeLast();
        }
        //TODO probably this could be simplified
        try {
            if (EventType.CreateMatchCommand.name().equals(messageType)) {
                processedMessageIds.add(key);

                Message<CreateMatchCommandPayload> message = objectMapper.readValue(messagePayloadJson, new TypeReference<Message<CreateMatchCommandPayload>>() {
                });
                //use CorrelationContext to get consistent correlation id without passing it through Application Layer
                CorrelationContext.set(message.getCorrelationid().toString());


                CreateMatchCommandPayload createMatchCommand = message.getData();
                Match match = createMatchCommand.toMatch();
                createMatchUseCase.create(match);
            } else if (EventType.CreateMatchesCommand.name().equals(messageType)) {
                processedMessageIds.add(key);

                Message<List<CreateMatchCommandPayload>> message = objectMapper.readValue(messagePayloadJson, new TypeReference<Message<List<CreateMatchCommandPayload>>>() {
                });
                //use CorrelationContext to get consistent correlation id without passing it through Application Layer
                CorrelationContext.set(message.getCorrelationid().toString());


                List<CreateMatchCommandPayload> createMatchesCommand = message.getData();
                createMatchesCommand.stream().map(CreateMatchCommandPayload::toMatch).forEach(createMatchUseCase::create);
            }
        } finally {
            CorrelationContext.clear();
        }


    }
}