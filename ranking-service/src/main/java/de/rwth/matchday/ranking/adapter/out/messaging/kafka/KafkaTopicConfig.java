package de.rwth.matchday.ranking.adapter.out.messaging.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Creates the ranking topic and the consumed match topic on startup if they do not exist (single broker: 1 replica),
 * so the listener can start before match-service has published anything.
 */
@Configuration
@ConditionalOnProperty(name = "messaging.provider", havingValue = "kafka")
public class KafkaTopicConfig {

    @Bean
    public NewTopic rankingEventsTopic(@Value("${messaging.topic.ranking-events}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic matchEventsTopic(@Value("${messaging.topic.match-events}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }
}
