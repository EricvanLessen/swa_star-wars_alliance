package de.rwth.matchday.availability.adapter.out.messaging.kafka;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.availability.domain.MatchId;
import de.rwth.matchday.availability.domain.PlayerId;
import de.rwth.matchday.availability.domain.TeamId;
import de.rwth.matchday.availability.port.out.SendLineupProposalPort;
import de.rwth.matchday.common.messages.kafka.Message;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "lineup.client.provider", havingValue = "kafka")
public class KafkaLineupProposalAdapter implements SendLineupProposalPort {

    private static final Logger log = LoggerFactory.getLogger(KafkaLineupProposalAdapter.class);
    private static final String EVENT_TYPE = "All_Availabilities_Submitted";

    private final KafkaTemplate<UUID, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String lineupTopic;

    public KafkaLineupProposalAdapter(
            KafkaTemplate<UUID, String> kafkaTemplate,
            ObjectMapper objectMapper,
            @Value("${messaging.topic.lineup-events}") String lineupTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.lineupTopic = lineupTopic;
    }

    /**
     * Match your local SendLineupProposalPort signature here.
     * If your port only takes (MatchId, TeamId, List<PlayerId> availablePlayers),
     * delegate to publishToLineup(matchId, teamId, availablePlayers, Set.of()).
     */
    @Override
    public void sendProposal(MatchId matchId, TeamId teamId, List<PlayerId> availablePlayers) {
        publishToLineup(matchId, teamId, availablePlayers, Set.of());
    }

    public void publishToLineup(
            MatchId matchId,
            TeamId teamId,
            Collection<PlayerId> availablePlayers,
            Collection<PlayerId> maybePlayers) {
        Set<UUID> available = availablePlayers == null ? Set.of()
                : availablePlayers.stream().map(PlayerId::value).collect(Collectors.toUnmodifiableSet());
        Set<UUID> notSure = maybePlayers == null ? Set.of()
                : maybePlayers.stream().map(PlayerId::value).collect(Collectors.toUnmodifiableSet());

        AllAvailabilitiesSubmittedPayload  payload = new AllAvailabilitiesSubmittedPayload(UUID.randomUUID(),List.of(new AvailabilitySubmittedPayload(
                matchId.value(),
                teamId.value(),
                available,
                notSure)));

        Message<AllAvailabilitiesSubmittedPayload> message = new Message<>(EVENT_TYPE, payload);
        message.setCorrelationid(matchId.value());

        String json;
        try {
            json = objectMapper.writeValueAsString(message);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize " + EVENT_TYPE, e);
        }

        ProducerRecord<UUID, String> record = new ProducerRecord<>(lineupTopic, matchId.value(), json);
        record.headers().add("type", EVENT_TYPE.getBytes(StandardCharsets.UTF_8));
        try {
            kafkaTemplate.send(record).whenComplete((result, error) -> {
                if (error != null) {
                    log.error("Failed to publish {} for match {} team {}: {}",
                            EVENT_TYPE, matchId.value(), teamId.value(), error.getMessage());
                } else {
                    log.info("Published {} for match {} team {} to {}-{}@{}",
                            EVENT_TYPE, matchId.value(), teamId.value(), lineupTopic,
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset());
                }
            });
        } catch (RuntimeException e) {
            log.error("Failed to send {} for match {}: {}", EVENT_TYPE, matchId.value(), e.getMessage());
        }
    }
}