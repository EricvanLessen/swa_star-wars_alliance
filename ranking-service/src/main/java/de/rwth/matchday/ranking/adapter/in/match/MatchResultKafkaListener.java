package de.rwth.matchday.ranking.adapter.in.match;

import de.rwth.matchday.ranking.common.Message;
import de.rwth.matchday.ranking.domain.model.ranking.TeamPlayerRanking;
import de.rwth.matchday.ranking.port.in.RecordMatchResultUseCase;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

/**
 * (incoming) Kafka adapter - choreography: confirmed or changed match results of match-service on the
 * ranking topic trigger "Update ranking". Commands and unrelated/self-published events are ignored.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "messaging.provider", havingValue = "kafka")
public class MatchResultKafkaListener {
    static final String RESULT_CONFIRMED_TYPE = "MatchResultConfirmedEvent";
    static final String FINAL_RESULT_CHANGED_TYPE = "FinalMatchResultChangedEvent";

    private final RecordMatchResultUseCase recordMatchResultUseCase;
    private final ObjectMapper objectMapper;

    // idIsGroup = false: the consumer group is spring.kafka.consumer.group-id (ranking-service), not the listener id
    @KafkaListener(
            id = "ranking-match-results",
            idIsGroup = false,
            topics = "${messaging.topic.ranking-events:ranking}"
    )
    public void messageReceived(String messageJson, @Header(name = "type", required = false) String messageType) {
        if (!RESULT_CONFIRMED_TYPE.equals(messageType) && !FINAL_RESULT_CHANGED_TYPE.equals(messageType)) {
            log.debug("Ignoring {} message on the ranking topic", messageType);
            return;
        }
        try {
            Message<MatchResultConfirmedPayload> message = objectMapper.readValue(messageJson, new TypeReference<>() {
            });
            TeamPlayerRanking ranking = recordMatchResultUseCase.recordMatchResult(message.getData().toCommand());
            log.info("Processed {} for match {} of team {} ({} players ranked)",
                    messageType, message.getData().matchId(), ranking.getTeamId(), ranking.getRanking().size());
        } catch (Exception e) {
            // a broken message must not block the partition - log and skip
            log.error("Could not process {} message: {}", messageType, e.getMessage());
        }
    }
}