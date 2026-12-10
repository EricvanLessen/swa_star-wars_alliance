package de.rwth.matchday.player.adapter.out.kafka;

import de.rwth.matchday.common.messages.kafka.CorrelationContext;
import de.rwth.matchday.common.messages.kafka.Message;
import de.rwth.matchday.player.domain.model.player.Player;
import de.rwth.matchday.player.domain.model.team.Team;
import de.rwth.matchday.player.port.out.PlayerCreatedPublisher;
import de.rwth.matchday.player.port.out.TeamCreatedPublisher;
import lombok.RequiredArgsConstructor;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

/*
 * Helper to send messages, currently nailed to Kafka, but could also send via AMQP (e.g. RabbitMQ) or
 * any other transport easily
 */
@RequiredArgsConstructor
@Component
public class MessageSender implements PlayerCreatedPublisher, TeamCreatedPublisher {

    @Value( "${matchday.topic-name:ranking}")
    public String topicName;
    @Value("${kafka.group:player-service}")
    public String groupId;
    @Value("${kafka.source:player-prime}")
    public String source;
    private final KafkaTemplate<UUID, String> kafkaTemplate;

    private final ObjectMapper objectMapper;

    @Bean
    public NewTopic autoCreateTopicOnStartupIfNotExistant() {
        return TopicBuilder.name(topicName).partitions(1).replicas(1).build();
    }

    private void send(String topic, UUID key, Message<?> m) {
        try {
            //set "header" fields (not really headers in our case)
            m.setGroup(groupId);
            m.setSource(source);
            m.setCorrelationid(UUID.randomUUID()); //Start of the Workflow

            // avoid too much magic and transform ourselves
            String jsonMessage = objectMapper.writeValueAsString(m);

            // wrap into a proper message for Kafka including a header
            ProducerRecord<UUID, String> record = new ProducerRecord<UUID, String>(topic, key, jsonMessage);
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
    public void publishPlayerCreated(Player player) {
        PlayerCreatedPayload payload = PlayerCreatedPayload.from(player);
        send(topicName, player.getId().playerId(), new Message<PlayerCreatedPayload>(EventType.PlayerCreatedEvent.name(), payload));
    }

    @Override
    public void publishTeamCreated(Team team) {
        TeamCreatedPayload payload = TeamCreatedPayload.from(team);
        send(topicName, team.getId().teamId(), new Message<TeamCreatedPayload>(EventType.TeamCreatedEvent.name(), payload));

    }
}