package de.rwth.matchday.llm.adapter.in.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Same topics (and partitions) as LlmKafkaTopicConfig in lineup-service - whoever starts first creates them.
 */
@Configuration
@ConditionalOnProperty(name = "messaging.kafka.enabled", havingValue = "true")
public class KafkaTopicConfig {

    @Bean
    public NewTopic adviceRequestsTopic(@Value("${messaging.topic.advice-requests}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic adviceRepliesTopic(@Value("${messaging.topic.advice-replies}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }
}
