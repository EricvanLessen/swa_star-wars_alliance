package de.rwth.matchday.match.adapter.out.kafka;

import de.rwth.matchday.common.messages.kafka.CorrelationContext;
import de.rwth.matchday.common.messages.kafka.Message;
import de.rwth.matchday.match.domain.model.match.Match;
import de.rwth.matchday.match.port.in.FinalizeMatchUseCase;
import de.rwth.matchday.match.port.out.FinalMatchResultChangedPublisher;
import de.rwth.matchday.match.port.out.MatchCreatedPublisher;
import de.rwth.matchday.match.port.out.MatchResultConfirmedPublisher;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

/*
 * Helper to send messages, currently nailed to Kafka, but could also send via AMQP (e.g. RabbitMQ) or
 * any other transport easily
 */
@RequiredArgsConstructor
@Component
public class MessageSender implements MatchCreatedPublisher, MatchResultConfirmedPublisher, FinalMatchResultChangedPublisher {

    @Value( "${matchday.lineup.topic-name:lineup}")
    public String lineupTopicName;
    @Value("${matchday.ranking.topic-name:ranking}")
    public String rankingTopicName;
    @Value("${kafka.group:match-service}")
    public String groupId;
    @Value("${kafka.source:match-prime}")
    public String source;
    private final KafkaTemplate<UUID, String> kafkaTemplate;

    private final ObjectMapper objectMapper;

    @Bean
    public NewTopic autoCreateTopicOnStartupIfNotExistant() {
        return TopicBuilder.name(lineupTopicName).partitions(1).replicas(1).build();
    }

    // same partitions as in ranking-service, which also creates this topic
    @Bean
    public NewTopic autoCreateMatchTopicOnStartupIfNotExistant() {
        return TopicBuilder.name(rankingTopicName).partitions(1).replicas(1).build();
    }

    private void send(String topic, UUID matchId, Message<?> m) {
        try {
            //set "header" fields (not really headers in our case)
            m.setGroup(groupId);
            m.setSource(source);
            m.setCorrelationid(UUID.fromString(CorrelationContext.get()));

            // avoid too much magic and transform ourselves
            String jsonMessage = objectMapper.writeValueAsString(m);

            // wrap into a proper message for Kafka including a header
            ProducerRecord<UUID, String> record = new ProducerRecord<UUID, String>(topic, matchId, jsonMessage);
            record.headers().add("type", m.getType().getBytes());

            // and send it
            kafkaTemplate.send(record);
            CorrelationContext.clear();
        } catch (Exception e) {
            CorrelationContext.clear();
            throw new RuntimeException("Nachricht konnte nicht umgewandelt und versendet werden : "+ e.getMessage(), e); //TODO maybe create new ExceptionClass
        }
    }

    @Override
    public void publishMatchCreated(Match match) {
        MatchCreatedEventPayload payload = MatchCreatedEventPayload.from(match);
        Message<MatchCreatedEventPayload> message = new Message<MatchCreatedEventPayload>(EventType.MatchCreatedEvent.name(), payload);
        send(lineupTopicName, match.getId().matchId(), message);
    }

    @Override
    public void publishMatchResultConfirmed(Match match) {
        Message<MatchResultConfirmedEventPayload> message = new Message<MatchResultConfirmedEventPayload>(EventType.MatchResultConfirmedEvent.name(), MatchResultConfirmedEventPayload.from(match));
        send(rankingTopicName, match.getId().matchId(), message);
    }
    //TODO maybe create a specific Payload Entity to define what to send and what not
    @Override
    public void publishFinalMatchResultChanged(MatchResultChangedInfo info) {
        Message<MatchResultChangedInfo> message = new Message<>(EventType.FinalMatchResultChangedEvent.name(), info);

        send(rankingTopicName, info.newMatch().getId().matchId(), message);
    }
}