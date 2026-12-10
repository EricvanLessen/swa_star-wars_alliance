package de.rwth.matchday.lineup.adapter.in.kafka.ranking;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * The listener cannot start on a missing topic - create it if lineup-service starts before ranking-service.
 */
@Configuration
@ConditionalOnProperty(name = "messaging.ranking-updates.enabled", havingValue = "true")
public class RankingKafkaTopicConfig {

    @Bean
    public NewTopic rankingEventsTopic(@Value("${messaging.topic.ranking-events}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }
}
